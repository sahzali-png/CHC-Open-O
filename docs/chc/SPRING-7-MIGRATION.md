# CHC upgrade: Spring 5.3 / javax → Spring 7 / Jakarta EE 11

**Branch:** `upgrade/java-25`   **Started:** 2026-12-25
**Status:** see "Test results" and "Not done yet" below.

## Why
Spring Framework 5.3 and everything built on `javax.*` stopped getting free security fixes in 2024.
The December 2026 security review ([SECURITY-FIXES-2026-12.md](SECURITY-FIXES-2026-12.md)) found
known vulnerabilities in Spring 5.3 and Tomcat 9 that have no fix on those lines.

The original plan (in [JAVA-25-UPGRADE.md](JAVA-25-UPGRADE.md)) was Spring 6. That target changed:
Spring 6.2's last free release (6.2.19) and Tomcat 10.1.50 still have known, unfixed CVEs (6 and
20 respectively, checked against OSV on 2026-12-25), so moving to them would leave the review's
findings open. The current, supported lines are used instead.

## Summary in plain language
- The app moves from the old `javax.*` Java EE APIs to `jakarta.*` (Jakarta EE 11) and onto the
  current releases of its main frameworks.
- About 2,100 Java and XML files changed because of the package rename alone. The rename was done
  by a script, not by hand.
- The rest of the changes are the places where the new versions behave differently. Each one is
  listed below with the reason.

| Component | Before | After |
|---|---|---|
| Servlet container | Tomcat 9.0.124 (`javax`) | **Tomcat 11.0.30** (Jakarta EE 11) |
| Spring Framework | 5.3.39 | **7.1.1** |
| Spring Security | 5.x / 6.5 | **7.2.1** |
| Hibernate ORM | 5.6.15 | **7.4.18** |
| JPA | 2.2 (`javax.persistence`) | **3.2** (`jakarta.persistence`) |
| Struts 2 | 6.x | **7.5.1** |
| Apache CXF | 3.6.9 | **4.2.5** |
| OWASP CSRFGuard | 4.x (`javax`) | **4.5.0-jakarta** |
| JSTL | 1.2 | **3.0** (glassfish impl 3.0.1) |
| JUnit Jupiter (modern tests) | 5.10 | **6.1** (needed by Spring 7's test support) |

## What changed that is not just the rename

### Hibernate 7
| Change | Why |
|---|---|
| `Session.save/update/saveOrUpdate/delete` → `persist/merge/remove` | Removed in Hibernate 7. |
| Legacy `Criteria` queries rewritten with JPA Criteria (`DemographicDaoImpl.search`, `CaseManagementNoteDAOImpl.search`, `ClientReferralDAOImpl.search`, PMmodule `ProviderDaoImpl.search`) | Legacy Criteria was removed. The demographic search now uses bound parameters throughout (it used to build SQL from the search text) and tests columns that exist. |
| `ca.openosp.openo.utility.hibernate.HibernateTemplate` / `HibernateDaoSupport` / `HibernateCallback` (new) | Spring 7 removed its `HibernateTemplate`. This is a small replacement with the methods OpenO uses, so the ~40 DAOs that used it needed only an import change. |
| `HibernateTemplate.persistNow()` | Template sessions are bound to the Spring transaction but have no Hibernate transaction of their own, so Hibernate 7 delays IDENTITY inserts and a new entity's id stays `null` after saving. Hibernate 5's `save()` inserted at once. `persistNow()` runs the insert right away, so code that reads the id after saving keeps working. |
| Bare `?` and `?0` query parameters | Hibernate 6+ rejects JDBC-style `?`. The template renumbers `?0…` to `?1…`; five JPQL queries with bare `?` were numbered (`OMDGatewayTransactionLogDao`, `OscarAppointmentDaoImpl`). `ProgramFunctionalUserDAOImpl` had `?0/?1` bound at 1/2, an existing bug, now fixed. |
| Boolean properties compared with `0`/`1` | Hibernate 6+ refuses `x.archived = 0` when `archived` is a boolean. 44 comparisons in 18 files now use `false`/`true`. Found by a script that looks up each property's type on its entity; native SQL was left alone. |
| Queries with several entities in `FROM` and no `SELECT` (about 100, e.g. `FROM Appointment a, Provider p`) | Hibernate 5 returned an `Object[]` of the roots; Hibernate 7 rejects them. Each now starts with `SELECT a, p`, listing the aliases in `FROM` order, so callers get the same arrays. Rewritten by a script; queries that already had a `SELECT` were left alone. |
| Column names used as properties in HQL (`last_name`, `ohip_no`, `program_id`, `service_code`, `status`, …) | Hibernate 5 copied unknown bare names into the SQL; Hibernate 7 rejects them. Replaced with the mapped property names. |
| Numbers compared with quoted text and vice versa (`cr.status != 4` on a text column, `appointmentNo <> '0'` on a number) | Hibernate 7 checks types. Literals now match the property type. |
| `IS NOT EMPTY` on text columns | Only valid on collections now; replaced with `<> ''`. |
| `hibernate.query.native.prefer_jdbc_datetime_types = true` (all Spring contexts) | Native queries would otherwise return `java.time` values; the code casts them to `java.util.Date`. |
| `(BigInteger)` casts on native `count(*)` results → `Number` (14 places) | Hibernate 7 returns `Long` for `BIGINT`. |
| Every static query checked against the Hibernate 7 model | A probe extracted 1,426 query strings from the DAOs and ran each through Hibernate 7's query parser against the full entity model (no database). All pass except three that name fields their entity does not have (`CaisiFormDaoImpl` ×2, `FormBCAR2020Dao`), which were already broken on Hibernate 5 and are left as they are. 117 queries built at run time could not be checked this way. |
| `@NotFound` removed from two `@OneToMany` collections, `@BatchSize` from nine to-one fields | Hibernate 5 ignored both there; Hibernate 7 rejects them. No behaviour change. |
| `hibernate-scan-jandex` added | Hibernate 7 moved `persistence.xml` class scanning to this module. Without it, no `@Entity` class is found. |
| `jakarta.transaction-api` added | Needed at runtime, no longer brought in by Hibernate. |
| `*.hbm.xml` files kept and read by Hibernate's native hbm binder | Hibernate 7.4 still reads hbm.xml (with a deprecation warning). Its optional hbm→mapping.xml transformation is **not** turned on: it treats every getter on a mapped class as a column (for example `Provider.getFullName()`), which would break queries on MariaDB. Converting the 35 hbm files to annotations is a later, separate job. |
| `OscarMySQL5Dialect` now extends `MySQLDialect` | The old MySQL 5 dialect classes were removed. |
| `sessionFactory` beans marked `primary` | Spring 7's JPA factory bean also exposes a Hibernate `SessionFactory`, so autowiring by type found two. |

### Spring 7
| Change | Why |
|---|---|
| `JaxWsAwareCommonAnnotationBeanPostProcessor` (new), registered first in `applicationContext.xml` | Spring 5/6 left `@Resource WebServiceContext` fields to CXF; Spring 7 tries to inject them itself and fails at startup. This restores the old behaviour. |
| EhCache 2 cache manager → Caffeine (`CaffeineCacheManager`, `maximumSize=250, expireAfterWrite=1d`); `ehcache.xml` deleted | Spring 6+ dropped EhCache 2 support. No code uses `@Cacheable`. |
| Spring `@Required` removed (9 files) | Removed in Spring 6. |
| Jackson JAX-RS providers → `com.fasterxml.jackson.jakarta.rs.*`, `JakartaXmlBindAnnotationIntrospector` | Jakarta versions of the same classes. |
| OAuth2 client: `RestClientClientCredentialsTokenResponseClient` | The old token client was removed. |

### Web layer (Tomcat 11, Struts 7, JSP)
| Change | Why |
|---|---|
| `web.xml` → Servlet 6.1 schema; `persistence.xml` → JPA 3.2 | Jakarta EE 11 descriptors. |
| JSP taglib URIs: `http://java.sun.com/jsp/jstl/*` → `jakarta.tags.*` (about 1,100 directives in 829 JSPs); OWASP encoder URI → `owasp.encoder.jakarta` | JSTL 3 and the Jakarta encoder only declare the new URIs, and Tomcat 11 has no fallback, so every JSP using JSTL would fail to compile. |
| File uploads → `commons-fileupload2-jakarta-servlet6` (5 servlets/actions) | commons-fileupload 1.x is `javax`-only. |
| Struts actions: `com.opensymphony.xwork2.*` → `org.apache.struts2.*`; `*Aware` interfaces → `withServletRequest/withSession` | Struts 7 package moves. |
| ESAPI `ClickjackFilter` → `ca.openosp.openo.app.ClickjackFilter` (new) | ESAPI has no Jakarta build. Same behaviour: sets `X-Frame-Options`. |
| `context.xml` moved from `src/main/resources/META-INF` to `src/main/webapp/META-INF`, `sameSiteCookies` `strict` → `lax` | **Existing bug:** under `src/main/resources` the file was packaged into `WEB-INF/classes`, where Tomcat never reads it, so the session cookie never had a SameSite attribute (and the resource cache size was never applied). Lax rather than strict so links from email or other systems keep the user signed in. SAML sign-in still works: the IdP's cross-site POST arrives without the old session, and `SSOLogin2Action` starts a new one anyway. Checked in a browser: the cookie is now `SameSite=Lax`; a cross-site form POST arrives without the session cookie; a cross-site link keeps it. |
| `jspc-maven-plugin` 3.0.0 → 5.0.0 with Jasper 11.0.30 | The old plugin compiles `javax` JSPs only. `mvn -Pjspc package` now compiles all 1,339 JSPs. |
| `session.getValue(…)` → `session.getAttribute(…)` (117 calls in 112 JSPs) | `HttpSession.getValue` was removed in Servlet 6; those pages would have failed with HTTP 500 on first use. Found by the JSP precompile. |
| `org.apache.commons.beanutils` → `beanutils2` in 4 JSPs; `admin/manageFlowsheetsUpload.jsp` → fileupload2 (with a 5 MB limit); `hospitalReportManager/displayHRMReport.jsp` reads the CSRF token through the CSRFGuard 4 token service | Same: classes that no longer exist. |
| `@StrutsParameter` on 1,248 action members; `struts.parameters.requireAnnotations=true` | Struts 7 only fills an action setter marked `@StrutsParameter`, and only follows a nested name such as `caseNote.note` through a getter marked `@StrutsParameter(depth = n)`. Before this, any public setter or getter chain on an action could be reached from a request, including the 27 getters that return DAOs or managers (for example `programManager.x=…`). What was annotated: the 1,192 setters that take plain values (strings, numbers, booleans, dates, and arrays or lists of them), which is what forms post; and 56 getters for model objects that a linked JSP really posts nested fields into (the action's result JSP or a page that names the action), each at the depth used there (`clinic.*`, `caseNote.*`, the 30 provider preference pages, PMmodule program edit, `issueCheckList[i].…`). Not annotated: the 226 setters that take DAOs, managers, services, servlet objects or model objects. The selection was done by a reflection inventory of all 473 mapped actions plus a scan of the webapp's form fields, URLs and script for nested names. |
| `struts.xml`: `struts.mapper.alwaysSelectFullNamespace=false`, `struts.actionConfig.fallbackToEmptyNamespace=true` | Struts 7 changed both defaults. With the new values every action with a slash in its name (`tickler/ListTicklers`, `messenger/DisplayMessages`, `oscarRx/choosePatient`, …) returned 404. |
| `struts.xml`: `struts.allowlist.packageNames=ca.openosp` | Struts 7 turns the OGNL allowlist on. OpenO's own classes are allowed; JDK and framework classes stay blocked. |
| Devcontainer image `tomcat:9.0.124-jdk25-temurin-noble` → `tomcat:11.0.30-jdk25-temurin-noble` | No known vulnerabilities in 11.0.30 (OSV, 2026-12-25). The drugref image is a separate app and stays on Tomcat 9. |

### CSRF protection (CSRFGuard 4)
| Change | Why |
|---|---|
| `OscarCsrfGuardFilter` rewritten on the CSRFGuard 4 API | The 3.x API it used is gone. |
| `WEB-INF/csrfguard.js`: placeholders rejoined and the seven on/off placeholders quoted (`'%INJECT_FORMS%'`); token now written into the script | **Existing bug, found during this work:** a formatter commit after 2025-09-09 split the script's `%TOKEN_…%` placeholders, so since then the served script has been a JavaScript syntax error and no CSRF tokens were added to pages. Because `csrf_do_redirect` is off by default, CSRF failures were only logged, not blocked. CSRFGuard 4 also writes the token into the script instead of answering a separate request, and only replaces the on/off settings when they are quoted. Checked in a browser: the pre-migration build throws `Unexpected token '%'` on every page; the migrated build does not, and AJAX posts carry the token. |
| `CsrfGuardScriptFilter` (new) on `/csrfguard`, and `refererMatchDomain = true` | Because the token is now in the script, another site could include `/csrfguard` with a `<script>` tag and read it. The filter refuses requests the browser marks as cross-site (`Sec-Fetch-Site`), refuses requests with neither that header nor a Referer, and sends `Cross-Origin-Resource-Policy: same-origin`. |
| `<cxf:logging/>` removed from the two REST endpoint configs | Removed in CXF 4. It logged whole request and response bodies (patient data) at INFO; the root logger is at ERROR, so it never wrote anything by default. Left out on purpose. |

### Bugs that predate the migration, fixed on the way
| Where | Problem | Fix |
|---|---|---|
| `Login2Action` (MFA) | **Security.** Whether a code was checked against the account's stored secret or against a first-time-setup secret in the session was decided by a hidden form field, `mfaRegistrationFlow`. Posting `true` for an account that was already set up made the check use whatever setup secret the session held; with none it threw a NullPointerException (HTTP 500). In testing, the session was replaced between two password logins, so a cross-account takeover did not reproduce, but nothing in the MFA code itself prevented it. | Setup mode is now worked out from the account (`isMfaRegistrationRequired`). The setup secret is tied in the session to the security id it was issued for, and cleared once saved. The field is no longer bound. Checked: first-time setup, a later code login, and a forged `true` (now "Invalid MFA Code"). |
| `CaseManagementView2Action` `save` / `patientCPPSave` | **Security.** No permission or patient check before writing a CPP, which `saveCPP` also copies into the patient's eChart history. A request with `demographicNo=X` could write (now: blank) history for any patient. No screen posts to these methods. | Both now require `_eChart` write and access to that patient (`PatientAccessGuard`). |
| `EctConDisplayService2Action`, `EctConDisplayInstitution2Action` (`oscarEncounter/UpdateServiceSpecialists`, `UpdateInstitutionDepartment`) | **Security.** They delete and rewrite the service–specialist and institution–department mappings but checked only *read* access to `_con`. | Require `_con` update, like the other `EctConEdit*` actions. |
| MFA sign-in (`mfa_otp_handler.jsp`, `Login2Action`) | **Broken, and a security hole.** (1) The code page posted to `/mfa/loginMfa.do`, which exists only in the old Struts 1 config, so MFA sign-in could not be finished from the page. (2) The password step put `user` and the other signed-in values in the session before the code was checked, and `LoginFilter` takes `user` as signed in: after the password alone, pages such as the Tickler Manager and the Administration panel opened without the code (shown on the test deployment). (3) After a correct code, a stub (`resumePostAuthenticationFlow`) skipped the provider's preferences, facility, program and location steps, so the schedule page returned 500. (4) Wrong codes were unlimited. | The form posts to `login.do`. While the code is awaited, the session holds only the pending authentication result; after a correct code the session id changes and `completeSignIn()` runs, the same code a sign-in without MFA runs. Wrong codes are limited three ways: each counts as a failed sign-in (so the address is blocked after `login_max_failed_times`, the same rule as wrong passwords); five in one session end it; and `mfa_max_failed_codes` (default 10) per account within `mfa_lock_minutes` (default 15), across sessions and addresses, refuse MFA sign-in for that account for that long (`MfaAttemptLimiter`). A follow-up review pointed out that the per-session limit alone could be reset by repeating the password step. Each attempt is counted before the code is checked, in one atomic step, so simultaneous requests cannot all slip under the limit (a second review finding; a unit test fires 200 at once and exactly 10 pass). A code post with no pending sign-in in the session now fails cleanly instead of with a 500. The per-account counts live in the server's memory: lost on restart, not shared between servers. The MFA page's Bootstrap folder is exempt from `LoginFilter`, as the page is shown before sign-in. Checked on the test deployment: setup with the QR, a wrong code, a correct code landing on a working schedule, a later sign-in with the stored secret, pages refused before the code, lock-out after five wrong codes, the address block after ten wrong codes over two sessions, the per-account refusal with the address block turned off, the new session id, and an ordinary sign-in without MFA. |
| `LoginFilter`, `OscarBaseFilter` (exempt paths) | **Security.** Exempt prefixes were matched against the raw request URI, which Tomcat does not normalise, while Tomcat serves the normalised path. So `/oscar/mfa/../admin/admin.jsp`, `/oscar/ws/../…` or `/oscar/ops/../…` (also with `..;`) passed as exempt and reached the page without a signed-in session; `/ops/` skipped every custom filter. The pages tried had their own privilege tags and refused, but any page or action relying only on the sign-in filter was open. | Both match on the servlet path plus path info (decoded and normalised). Checked: all those forms now go to sign-in; `/ws/`, `/ops/` and the exempt pages still work; the smoke screens load. |
| `ClientSearchAction22Action` `search` / `attachSearch` | **Security.** The "search outside my programs" checkbox is only shown when that feature is on, but a posted `criteria.searchOutsideDomain=on` was honoured regardless. | Forced off unless `ClientManager.isOutsideOfDomainEnabled()`. A lookup by client number also skipped the program restriction entirely, so any client could be found by number; `DemographicDaoImpl.search(ClientSearchFormBean)` now applies it there too (regression test in `DemographicDaoTest`). |
| `ManagePatientLetters2Action`, `report/ManageLetters.jsp` | **Security.** Any user with *read* access to reports could upload a letter template. Templates are JRXML, whose expressions are Java code run on the server when a letter is generated. | Uploading now needs `_admin` write rights; the upload form is hidden from everyone else. Viewing and generating letters is unchanged. |
| `EctConsultationFormRequest2Action` (save, update, print preview, fax, e-send) | **Security.** The patient number and consultation id were taken from the form with only a role check. A user could change either to read, change, print or send another patient's consultation, including patients locked away from them. Shown on the test deployment: posting patient 1 with patient 3's consultation returned patient 3's consultation PDF. | Requires access to the posted patient's chart (plus `_con` write), and for an existing consultation that it belongs to that patient (`ConsultationAccess`). Checked after the fix: the same post is refused; the patient's own consultation still renders. A follow-up review found that the PDF builder (`ConsultationPDFCreator`) read a separate `reqId` parameter ahead of the checked id, so adding `reqId=<other consultation>` to an allowed request still printed the other patient's consultation (reproduced on the test deployment). It now uses the id the action checked. |
| `EctConsultationFormRequestPrintAction22Action` (`printPdf2.do`) | **Security.** Reachable directly with `reqId` and `demographicNo`, and only a role check: any patient's consultation could be printed. | Same checks (`_con` read). Checked: a mismatched request is refused; the patient's own prints. |
| `EctConsultationFormFax2Action` | **Security.** Same problem for faxing: another patient's consultation could be rendered and faxed to any number. | Same checks (`_con` read, because the fax screen is reached with read access). Checked: the mismatched fax post is refused. |
| Specialist eData URL (`EctConAddSpecialist2Action`, `SendingUtils`) | **Security (server-side request forgery).** Anyone with consultation write access could set a specialist's eData URL to any address, including internal ones such as the cloud metadata address, and the server would post the consultation (HL7) there when it was e-sent. | Changing the eData URL or keys now needs `_admin` write access. The URL must be https with no user name or password. If `consultation.edata.allowed_hosts` is set, the host must be listed. Before sending, the host's addresses are checked: internal addresses (loopback, private, carrier-grade NAT, reserved and benchmarking ranges, IPv6 unique-local, and IPv6 forms that carry an internal IPv4 address such as NAT64 and 6to4) only for listed hosts, and link-local (also inside those IPv6 forms), wildcard and multicast never (`EDataUrlPolicy`). Checked: an http metadata URL is refused with a message on the form; https and empty URLs save. Redirects are not followed: before, a 303 from the eData host was followed as a GET to any address (shown with a local test server: the internal target was hit and the send reported 200); now the 303 is reported as a failed send. The DNS check does not stop a host whose answer changes between the check and the connection; the allowlist does. |
| `QueueDaoImpl.getQueueid` | **Security.** The queue name was concatenated into the query (injection), and unquoted, so it never matched. | Bound as a parameter. |
| `DrugDaoImpl.findByParameter` | **Security.** Column and value concatenated into native SQL; a drug name with an apostrophe broke it. | Column checked against a fixed list; value bound. |
| `DiagnosticCodeDaoImpl.findByRegionAndType` | Joined the code id to the code text, so it never matched: the BC billing form's diagnostic-code list was always empty. | Joins on the code. **The list will now show codes.** |
| `BillingDaoImpl.countBillingVisitsByProvider`, `DiagnosticCodeDaoImpl`, `DocumentDaoImpl` | Missing spaces between clauses (`?1AND`). | Spaces added. |
| `SecurityDaoImpl`, `ProgramDaoImpl`, `MdsZRGDaoImpl`, `ScheduleTemplateDaoImpl`, `DocumentDaoImpl`, `CaisiFormInstanceDaoImpl`, `BillingONCHeader1DaoImpl` | Queries used property names that do not exist (wrong case or name), so they failed on Hibernate 5 too. | Correct names. |
| `OscarLogDaoImpl.purgeLogEntries` | Compared the log date with a formatted string. | Compares with the date. |
| `web.xml` filter order | **Security.** The Struts 2 filter (added by 2025-09-10) was mapped to `/*` near the top of the filter list. It runs an action itself and does not pass the request on, so no filter mapped after it ever saw a `.do` request: `LoginFilter` (sign-in and inactivity time-out), `CSRFGuard`, `UserActivityFilter` (access audit), `DbConnectionFilter`, `LoggedInUserFilter`, `PMMFilter`, the clickjacking header, and the privacy-statement and response filters that are mapped to `*.do` by name. Signed-out requests reached the actions; their own privilege checks were the only guard. | Struts is now the last mapping, as under Struts 1 (a servlet, after all filters). `WebXmlFilterOrderTest` keeps it there. Checked: signed-out `.do` requests now redirect to `logout.jsp`; sign-in, MFA, smoke screens, tickler save, labels and a 300-page crawl behave as before. Results that differ were checked against the old order and are the same there (`GET /login.do` goes to `loginfailed.jsp`, `messenger/DisplayMessages.do` 404s, a tickler-page script error). CSRF failures are still only logged unless `csrf_do_redirect` is set, so nothing new is blocked (see "CSRF tokens on pages"). |
| Dead `struts.xml` mappings | The earlier count of twelve mappings to missing classes was wrong: those twelve are all inside comments, and every live mapping names a class that exists (`billing/CA/ON/moveMOHFiles` is served by `MoveMOHFiles2Action`). The real dead ends were results forwarding to pages that do not exist: three root-level immunization mappings (`CreateImmunizationSetConfig.do`, `DeleteImmunizationSets.do`, `ImmunizationSetDisplay.do`) pointing at a `/immunizationConfig/` folder that is not there, duplicates of the working ones under `oscarEncounter/immunization/config/`, with nothing linking to them; and nine results, in other actions, that the code never returns, all pointing at missing pages. | Removed the three duplicate mappings (now 404) and the nine results. New `StrutsConfigIntegrityTest` fails the build when `struts.xml` names a class that is not on the classpath, or a result forwards to a page that is not in the web application; pages that are linked but were never in this repository are listed there (see Not done yet), and the test also fails when one of them is added, so the list stays accurate. On the test server: starts cleanly, the immunization setup pages still load, smoke test at baseline. |
| Pregnancy pages (eChart *Pregnancy*) | `Pregnancy.do` forwarded to `pregnancy/list.jsp`, `success.jsp` and `complete.jsp`, which have never been in this repository, so listing, starting, completing and deleting a pregnancy all ended in a 404 (starting one still saved it first). Starting one also needed the optional, licensed SNOMED CT table just to name the four types, and failed without it. The action had no patient-level checks, completed and deleted by GET, and took a `codetype` parameter that picked any Spring bean by name. The eChart heading printed episode notes as raw HTML, and offered a "Migration tool" for a method that does not exist. | New pages: list; a confirm page (a GET only asks, the Start button POSTs, so a link from another site cannot create a pregnancy) that then opens the new ON AR Enhanced record; and a complete/delete form with a validated end date (`yyyy-MM-dd`, not in the future, not before the start). The action requires the `_pregnancy` right (read to list, write to change) that also controls the eChart heading, checks the user may open the patient for every value of `demographicNo` and `demographic_no` in a request (so a second value or the other spelling cannot slip past; this covers the AR form's allergy, medication, measurement, lab and save calls) and for the episode behind the AR form's latest-form and print-log calls (which must name an `ONAREnhanced` record), only changes current pregnancy episodes, and only by POST. The four type names are built in, and `codetype` must be `SnomedCore`. The eChart heading encodes notes and titles, and the migration entry is gone. Note that the stock data gives doctors no access (`o`) on `_pregnancy`, so the heading stays hidden until a clinic grants it. Tested in the browser with the right granted for the run: start, refused second start, list, refused blank and future dates, complete (HTML in notes shown as text), delete, and refused GET changes, other bean names, bad patient numbers and unknown episodes. |
| Modern tests left out of the suite | The modern suite's includes listed folders, and test classes outside them never ran by default: `ParameterizedClauseTest`, `DynamicWSS4JInInterceptorTest`, `RptReportCreatorParameterizedTest`, `EctDisplayRx2ActionSortTest`, `ProfessionalSpecialistDaoDTOIntegrationTest`, `Doc2PDFIntegrationTest` (and, until the row below, the `utility` tests). One of them failed: `Doc2PDF` gave no PDF at all for empty HTML, because iText refuses to close a document with no pages ("The document has no pages"); the error was only logged and the response left empty. | The suite includes every `*Test.java`/`*Tests.java` (the `archive` exclude stays). `Doc2PDF` marks the first page used before closing, so empty HTML gives a blank one-page PDF; only on page 1, so a trailing page break adds no blank page. New tests cover the Base64 path and a multi-page document. Modern suite: 557 run, the same 9 known failures as before. |
| Small uploads (all upload actions) | Struts 7 keeps uploads below its buffer size in memory (`StrutsInMemoryUploadedFile`): `isFile()` is false until `getContent()` writes the bytes to a file in the upload directory. `PathValidationUtils.toFile`, which all 30 upload call sites use, checked `isFile()` first and threw "UploadedFile content is not a File", so small files (a 24-byte document; 200 KB worked) failed with 500 in the document manager, eForm uploads, HRM, measurement and demographic imports and the rest. | `toFile` calls `getContent()` first and validates the file it returns (still must be a regular file in an allowed temp directory). Tests in `PathValidationUtilsTest` use the real Struts classes: in-memory and on-disk uploads, and an in-memory upload written outside the temp directories is still refused. The `utility` tests (`PathValidationUtilsTest`, `HtmlEncodingUtilsTest`, 62 tests) were not in the modern suite's includes and never ran by default; they are now. Checked on Tomcat 11: a 24-byte and a 200 KB document and a 70-byte eForm image upload are stored intact; Struts removes its temporary files. |
| CSRF tokens on pages | Once CSRFGuard saw actions (row above), it logged posts without a token: the eChart side panels (`displayTickler.do`, `displayLabs.do`, `displayForms.do` and the rest), `CaseManagementEntry.do`, `SpecialistList.do`, `DocumentDescriptionTemplate.do`, `updateDrugrefDB.do`. Only about 55 JSPs loaded the CSRF script, so most pages, the eChart among them, sent no token, and turning on `csrf_do_redirect` would have broken them. The script also hooked only XMLHttpRequest, not `fetch`. Signed out, `logout.jsp` and `logout.do` redirected to each other forever, because `LoginFilter` now runs before Struts and did not exempt `logout.do`. | New `CsrfGuardScriptInjectionFilter` (`*.jsp`, `*.do`, after CSRFGuard) adds the script tag before `</head>` of every HTML document that does not load it already. It streams: only the start of a document is held until `</head>`, so forwards, includes and flushes are unaffected; fragments, JavaScript served as HTML, AJAX requests and non-HTML output pass straight through. `csrfguard.js` loads once per page and adds the token to same-site `fetch` requests too. The token is kept out of URLs: not in links, GET forms or form actions (`inject-into-attributes`, `inject-get-forms`, `inject-form-attributes` false in `web.xml`, whose init-params override the properties file). GET is not protected, and URL tokens would have gone into access logs and history from every page. POST forms carry it as a hidden field, which `OscarCsrfGuardFilter` also reads from multipart bodies; forms that post to another site get no token. `LoginFilter` exempts `logout.do`. Tests: `CsrfGuardScriptInjectionFilterTest`, `LoginFilterExemptionTest`. Checked on Tomcat 11 with `csrf_do_redirect=true`: eChart side panels and note save; prescription search and `WriteScript`; a 200 KB document upload (token only in the multipart body); tickler, admin and day-sheet pages; smoke screens and a 300-page crawl (same results as before). No post was refused except a deliberate one without a token, which still redirects to `index.jsp?csrfRedirect=true`. A cross-site form post arrives without the session cookie (SameSite=Lax) and saves nothing. The script is still refused to cross-site requests (403). `csrf_do_redirect` stays off by default; it can now be turned on. |
| CAISI client search (`PMmodule/ClientSearch2.do`) | With CAISI on and `caisi.search.workflow=true` (the default), the main-menu and day-sheet Search link opened this action, whose `form` and `search` results name Tiles pages (`page.pmm.client.searchform`, `…searchresults`) that are not in this code base: a 404. The attach-client-to-note search did render but always found nobody, because the program list it filters by (`program_domain`) is set by `PMMFilter`, which never ran on actions (row above). With CAISI off, `PMMFilter` failed with `NoSuchBeanDefinitionException` on every `/PMmodule/` page, because its beans are only loaded with CAISI. | The Search links open the standard patient search, which applies the same program-domain limit under CAISI; the two missing results redirect there. `PMMFilter` passes requests on when CAISI is not loaded. With the filter order fixed, the attach search finds the provider's clients. The standard search pages (`demographicsearchresults.jsp`, `demographicsearch2apptresults.jsp`, `admin/demographicmergerecord.jsp`) honoured `outofdomain=true` from anyone; it now needs `_search.outofdomain`, the privilege that shows the "search outside domain" button. Checked with CAISI on, out-of-domain search off and a synthetic patient outside the provider's program: the Search link opens the standard search; the attach search lists the provider's clients and not that patient; the standard search leaves it out, and `outofdomain=true` lists it only for a role holding `_search.outofdomain` (the old page listed it for anyone). |
| Report generation (all JasperReports output: patient and chart labels, letters, appointment receipts, Rourke and BCAR prints, billing reports) | `commons-beanutils` was removed from the build on 2026-01-30 (a2f2908fa), but JasperReports 6 needs it to read `.jrxml` files. Every report failed with `NoClassDefFoundError: org/apache/commons/beanutils/MethodUtils` (HTTP 500). Separately, three BC remittance templates (`msppremsum.practsum.jrxml`, `msppremsum.s23.jrxml`, `msppremsums23.jrxml`) imported `ca.openosp.openo.billings.MSP.*`, whose `MSPReconcile` has no `convCurValue`, so they could not compile even with the library. The BC remittance summary also loaded `msppremsum.s23_orphan.jrxml`, which never existed and which no template uses. | `commons-beanutils` 1.11.0 is back with `runtime` scope, so app code still cannot use it (1.11.0 has no known advisories; drop it with JasperReports 7). The three templates import `billings.ca.bc.MSP.MSPReconcile`. The missing sub-report is no longer loaded. New `ReportTemplateCompileTest` compiles all 40 templates as the app does (the 3 failed before the fix, all pass after). On Tomcat: the patient, address and chart labels went from 500 to PDF. |
| `jjwt` 0.13.0 | Declared but used by nothing; has an unfixed advisory (GHSA-j78m-9g88-c867). | Removed. |

### Libraries rebuilt for Jakarta (in `local_repo/`)
`java-saml 2.9.0-jakarta`, `hrm 4.3-jakarta`, `olis-service 20111111-jakarta`: converted with the
Apache Tomcat `jakartaee-migration` tool (`-profile=EE`), because no Jakarta release exists.

### Build
- OpenSAML 5 (needed by WSS4J for CXF 4) is only published to the Shibboleth repository, so the pom
  adds `https://build.shibboleth.net/maven/releases/`. Build machines need access to that host.
- **Compiled to Java 25** (`<release>25</release>`, class file major version 69, since 2026-12-27).
  Building needs JDK 25; the dev container image and CI build inside it. Everything that reads the
  app's class files was checked:
  - Spring 7 (ASM), Hibernate 7 / Byte Buddy 1.18, AspectJ 1.9.27, JaCoCo 0.8.16, Mockito 5: support 25.
  - JSPs are compiled by Tomcat 11's own ECJ 4.41, which supports 25. All smoke-test screens and the
    500-page crawl gave the same results as with Java 21 classes.
  - JasperReports 6.21 compiles report expressions with its bundled ECJ 3.21, and 11 BC billing reports
    call app classes. Compiling all 40 `.jrxml` files gives the same result with Java 21 and Java 25
    classes (37 compile; the same 3 failed, since fixed: see "Bugs that predate the migration").
  - Drools 2.0 rules (prevention, flowsheets) are compiled by Janino 2.3.2, which looks classes up
    through the class loader. `prevention.drl` gives the same 7 warnings for a test child either way.
  - Two older class-file readers remain: `asm-3.3.1` (via cglib 2.2.2 via `commons-digester3`) and a
    BCEL copy inside JSTL. Neither showed up in any error in the test suites, the smoke test or the
    crawl; they were not traced further.

## Test results
All on JDK 25, 2026-12-25/26.

| Check | Before (upgrade/java-25 at 19f278cb3) | After |
|---|---|---|
| Legacy suite (JUnit 4/TestNG) | 3,154 run, 8 failed, 3 skipped | 3,154 run, **7** failed, 3 skipped (the same 7; `QueueDocumentLinkDaoTest` now passes) |
| Modern suite (JUnit 5) | 305 run, 2 failed, 7 errors | identical |
| Static HQL check (1,426 queries parsed by Hibernate 7) | n/a | all pass except 3 that were already broken |
| JSP precompile (`-Pjspc`) | n/a | 1,339 of 1,339 compile |
| Boot on Tomcat 11.0.30 with the devcontainer `server.xml` and demo database | boots on Tomcat 9 | boots in about 26 s, no errors |
| Browser smoke test: login, forced password change, day schedule, patient search, tickler list, messenger, inbox, admin, preventions, eChart, Rx, Ontario billing | all load | all load, same as before |
| Write test: add a tickler | saved | saved |
| **Java 25 bytecode** (2026-12-27): legacy / modern suites | 3,154 / 305 run at Java 21 bytecode | 3,155 run, 8 failed (the 7 known + flaky `QueueDocumentLinkDaoTest`) / 305 run, 2 failed, 7 errors: baseline |
| Java 25 bytecode on Tomcat 11: login, 10 smoke screens, tickler save, Rx preference and clinic address saves, 500-page crawl | Java 21 bytecode | same results; no class-version or JSP compile errors in the log |
| Java 25 bytecode: compile all 40 `.jrxml` reports (with `commons-beanutils` added to the test classpath) / run `prevention.drl` | 37 compile / 7 warnings | 37 compile / 7 warnings |
| Struts parameter check on (`requireAnnotations=true`), same suites | n/a | legacy 3,154 run, 8 failed (the 7 above plus `QueueDocumentLinkDaoTest`, which orders by a timestamp the test sets to the same second and fails at random); modern identical |
| Same, in the browser with refused parameters logged: login, smoke test, add tickler, save a provider preference (`rxPageSizeProperty.value`), save the clinic address (`clinic.*`), crawl of 500 linked pages | n/a | all work; 253 distinct parameters were refused and **none** had a setter or getter on its action, so none was bound before either; crafted `programManager.x` / `vacancyTemplateManager.x` are refused |

The failing tests are the same ones that fail before the migration (MCEDT keystore, FHIR builders,
`PreventionReportBuilderTest`). Lab, HRM, fax, SAML sign-in, REST/SOAP web services, drugref and
JasperReports output were not exercised by the browser test and need a manual pass.

## Not done yet
- **JasperReports stays at 6.21.5.** It has two deserialization advisories (GHSA-7c3f-cg9x-f3gr,
  GHSA-9wxq-mwqw-8hhg) fixed only in 7.0.7+. Version 7 cannot read the old JRXML format and has no
  converter, so the 40 templates (Rourke, BCAR, billing reports) must be converted and each checked by
  eye. Exposure is low: the advisories concern loading serialized `.jasper` files, OpenO only loads
  its own three bundled ones, and template upload is now admin-only.
- **Struts parameter annotations: simple setters are all open.** Every plain-value setter is
  annotated, which keeps today's behaviour. Some of them are set by the action's own code rather than
  by a form, and those could be unmarked one by one to tighten things further.
- **When a form field stops saving**, the likely cause is a missing annotation: find it with the
  `StrutsParameterAuthorizer` logger described in `struts.xml`.
- **Other filters were not reviewed for raw-URI checks.** `LoginFilter` and `OscarBaseFilter` now match on
  the normalised path; `PMMFilter` still checks `getRequestURI()` for `ProgramManager.do` (a
  restriction, so a traversal there would make it stricter, not looser). Pages that rely only on
  `LoginFilter`, with no privilege check of their own, were open to anyone before this fix.
- **Specialist eData: set `consultation.edata.allowed_hosts`** in `oscar.properties` to the hosts the
  clinic really sends to (see the eData row in the fixed table). Without it any public https host is
  accepted. Specialists saved before this change keep their stored URL; a plain http one now fails at
  send time with the usual "could not send" message, so check existing entries.
- **Program management (`PMmodule/ProgramManager.do`) does not work, before or after the migration.**
  The action fails to start (no `VacancyTemplateManager` bean since commit 2b69c3b35, 2025-12-19), and
  its results name Struts 1 Tiles definitions (`page.pmm.admin.list`) that Struts 2 cannot render.
- **Linked pages that are not in the repository.** Some `struts.xml` results still forward to pages that have
  never been in this repository (listed in `StrutsConfigIntegrityTest.KNOWN_MISSING_PAGES`), so these fail with a
  404 after the action has run: the
  *Lookup Field Editor* admin menu item (`Lookup/LookupTableList.do`), the program-management *Activity Report*
  on the report index, and the CAISI client, provider-search and vaccine report pages. They were broken before the
  migration. Fixing them means writing the pages, or removing the links and actions.
- **`WEB-INF/struts-config.xml` is not used.** It is the old Struts 1 configuration: `web.xml` does not load it,
  Struts 1 is not on the classpath, and almost all the classes it names are gone. It is left as a reference for
  the remaining 2Action migration; it can be deleted.
- **Manual testing still needed** for the areas the smoke test did not reach (see Test results).
- **Sign-out by link.** A link or redirect to `logout.do` from another site signs the user out (old behaviour;
  nothing is changed or read).
- **CI image:** `maven-project.yml` and `sonarcloud.yml` first pull the prebuilt
  `ghcr.io/<owner>/openo-tomcat-dev:latest`, which is rebuilt only from `main`/`develop`. Until it is
  rebuilt from this branch's Dockerfile (JDK 25), a pulled JDK 21 image cannot compile
  `<release>25</release>` ("release version 25 not supported"). The image could not be inspected from
  here.
- **Report output not checked by eye.** Templates now compile and labels print, but BC remittance,
  Rourke, BCAR, letters and receipts were not filled with real data and looked at; BC billing needs a
  BC-configured instance.
- Three queries reference fields that do not exist (`CaisiFormDaoImpl.getCaisiForms`,
  `getCaisiFormsByClientId`, `FormBCAR2020Dao` line 40); they fail today and on Hibernate 5.
