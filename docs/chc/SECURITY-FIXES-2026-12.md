# Security fixes, December 2026

This note covers the library upgrades and code fixes made after the December 2026 security review
("OpenO security review (December 2026)"). It lists what changed, what was deliberately left alone and
why, and what a site has to check before deploying.

## 1. Library upgrades

Commit `919adada8`. All upgrades stay on the javax / Spring 5.3 line.

| Library | Before | After |
|---|---|---|
| Struts | 6.8.0 | 6.13.0 |
| Apache CXF | 3.6.9 | 3.6.12 |
| Netty | 4.1.129 | 4.1.137 |
| Jackson | 2.21.1 | 2.21.7 |
| Log4j 2 | 2.25.3 | 2.25.5 |
| Spring Security | 6.3.9 | 6.5.11 |
| HL7 FHIR core (dstu3, r4, utilities) | 6.4.0 / 6.1.2.2 | 6.9.10 |
| OpenTelemetry API (via FHIR utilities) | 1.61.0 | 1.67.0 |
| Bouncy Castle | 1.79 | 1.85 |
| httpclient5 / httpcore5 | 5.4.4 / 5.3.4 | 5.6.4 / 5.4.3 |
| Guava | 33.4.8 | 33.7.2 |
| jsoup | 1.17.2 | 1.23.2 |
| FreeMarker | 2.3.33 | 2.3.35 |
| Xalan (+ serializer) | 2.7.2 | 2.7.3 |
| Neethi | 3.2.1 | 3.2.2 |
| nimbus-jose-jwt | 9.37.3 | 9.37.4 |
| AssertJ (tests) | 3.24.2 | 3.27.7 |

Removed: unused CXF modules (OAuth2, OAuth2-SAML, JOSE, WS-Transfer, WS-Notification, test utils) and,
with them, ActiveMQ 5.17. Nothing in the code or Spring configuration used them.

Struts' custom `defaultStack` in `struts.xml` was compared with Struts 6.13.0's `struts-default.xml`:
they are identical.

### Still vulnerable, and why

| Library | Why it stays |
|---|---|
| Spring Framework 5.3.39 | Fixes are in Spring 6/7, which need the Jakarta namespace. |
| Struts 6.13.0 (one critical) | Fixed in 7.5.0, which needs Jakarta. |
| spring-integration-file 5.5.20 | Fixed in 6.x, which needs Spring 6. |
| CSRFGuard 3.1.0 | 4.x needs Jakarta. |
| Reactor 3.4 / Reactor Netty 1.0 | Fixed releases target Spring 6; used by fax and DHIR with Spring 5.3 WebClient. |
| spring-retry 1.3.4 | 2.x targets Spring 6. |
| OGNL 3.3.5 | Pinned by Struts 6. |
| JasperReports 6.21.5 | 7.x is a major rewrite of the report API (42 classes use it). |
| commons-configuration 1.10, jjwt-impl 0.13.0 | No fixed release exists. |

All of these are part of the Spring 6 / Jakarta migration.

## 2. Code fixes

### 2.1 Certificate checking

- `CxfClientUtils.configureSsl` no longer trusts every certificate, no longer turns off host-name checks
  and no longer forces SSLv3.
- `MiscUtils.setJvmDefaultSSLSocketFactoryAllowAllCertificates()` is removed. The
  `misc.allow_all_ssl_certificates` setting now only logs a warning.
- CAISI Integrator client (`CxfClientUtilsOld`): certificates are verified by default. A site whose
  Integrator uses a self-signed certificate can set `INTEGRATOR_ALLOW_ALL_SSL_CERTIFICATES=true`
  temporarily (logged as a warning on every connection); the right fix is to import that certificate
  into the Java truststore.
- OntarioMD gateway (`OmdGateway`, used by DHDR): host-name checking is back on.
- MCEDT and HCV (`EdtClientBuilder`): the Ontario EBS certificate and host name are now verified. A site
  that cannot connect after upgrading (for example, behind a proxy that re-signs traffic) can set
  `MCEDT_ALLOW_ALL_SSL_CERTIFICATES=true` temporarily (logged as a warning on every connection) while it
  fixes the route or truststore.
- `CanadianVaccineCatalogueManager`: the trust-all code there is commented out and never runs.

### 2.2 Permission checks on Struts actions

193 `*2Action` classes had no `SecurityInfoManager.hasPrivilege()` check. 182 now check a privilege at
the start of `execute()` and throw `SecurityException` when it is missing. The security object for each
one was taken, where possible, from the `<security:oscarSec>` tag on the page the action shows, so the
action and its page agree. Rights are `r` for viewing and `w` for anything that saves; a role with `w`
or `x` also passes an `r` check.

11 actions are deliberately not checked: the login, SSO, MFA, login-agreement and logout steps (they run
before a full session exists), the printer list (no patient data), and four encounter widgets that already
inherit a patient-level `_demographic` check from `EctDisplayAction`.

**Before deploying**, compare the table in section 5 with your site's roles (Administration > Security >
Role privileges). The default roles have the objects used here. A custom role that could open one of
these pages before, without holding the listed object, will now get an error.

### 2.3 XML parsers (XXE)

New helper `ca.openosp.openo.utility.XmlSecurityUtils` returns DOM, SAX and JDOM2 parsers that never fetch
external entities, external DTDs or XInclude documents. Inline `<!DOCTYPE>` declarations still parse. 26
classes switched to it, including the MEDITECH and IHA POI lab upload handlers, OLIS, the dashboard
indicator template upload, the messenger, decision support, flowsheet, prevention and Rx configuration
loaders, and both `XmlUtils` classes.

### 2.4 Deserialization

`MiscUtils.deserialize(byte[])`, used for lab test values that arrive from other clinics through the
Integrator, now only accepts JDK strings, numbers, dates and collections, with size limits. The
traceability report upload uses the same filter. `CaisiIntegratorUpdateTask` still reads its own
temporary files without a filter; those are written by the same process moments earlier.

### 2.5 mysqldump password

The audit-log purge used to pass `--password=` on the `mysqldump` command line, where any local user could
see it in the process list. It now writes a temporary option file readable only by the application's OS
user (`--defaults-extra-file`) and deletes it afterwards.

### 2.6 Weak hashing and password logging

- Integrator `Facility`: removed debug logging that wrote the plain-text password and its hash, and the
  password comparison now runs in constant time. SHA-1 stays, because the Integrator protocol exchanges
  that hash.
- Not changed: HRM report decryption uses AES/ECB because that is the format Ontario's HRM service sends;
  the CIHI export's MD5 and the Integrator's MD5 checksum files are fixed by those file formats.

### 2.7 Default password

Removed the unused "redirect study site" URL, user name and password from `oscar_mcmaster.properties`.
No code read them.

### 2.8 Minor

`demographicupdatearecord.jsp`: the patient number in three redirects is now URL-encoded.

### 2.9 Patient- and record-level checks

The checks in 2.2 are role-level: they ask "may this user use this feature at all". Four actions also took a
patient or record number from the request, so a user with the feature could read or change a patient the
clinic had locked away from them by editing that number. These now check the patient too, through the new
helper `ca.openosp.openo.utility.PatientAccessGuard`. It requires `_demographic` read for that patient and
refuses patients marked "no access" for the user on `_demographic$<id>` or `_eChart$<id>`.

| Action | What is checked now |
|---|---|
| `ConsultationClinicalData2Action` | The `demographicNo` patient, plus `_con` read for that patient. A request with no patient is refused. |
| `ViewWCB2Action` | New form: the `demographic_no` patient. Existing form: the patient the stored form belongs to, plus `_billing` read. |
| `ClientManager2Action` (CAISI) | Every client the request names: the `id`, `clientId`, `headClientId` and `dependentClientId` parameters, the submitted admission, referral and restriction fields, the clients of any referral, admission or restriction looked up by id (including a submitted referral or restriction that carries an id), and every dependent of those clients. |
| `ProgramManagerView2Action` (CAISI) | Admit and override: the queue entry must belong to the submitted program and client. Admit, override, reject, team, status and batch discharge: the user must be on the staff of the program (or hold `_admin` write), and the client and their dependents must be accessible. Batch community discharge: the target must be a community program. Remote-queue removal: the referral must be queued on the Integrator for a program the user staffs. Any other write method is refused. |

Batch community discharge now applies the same service-restriction rule as a normal admission: a client with an
active restriction on the target program is skipped with a message, before being discharged.

**Before deploying:** CAISI program staff are now checked against the program's staff list (Program >
Staff). A case manager who could change a program's clients without being on its staff list will be
refused until they are added.

### 2.10 Struts message text (OGNL)

Code migrated from Struts 1 called `getText(key, value)` expecting `value` to fill `{0}`. In Struts 2 that
overload treats `value` as the default message, and Struts evaluates `${...}` in default messages as OGNL. A
client, program or facility name containing an expression could reach the evaluator. 82 calls in 13 actions now
pass their values as message arguments: through the new `ca.openosp.openo.utility.TextArgs`, or as a
`String[]` where there were two values. Calls whose default is a fixed text were left alone.

The CAISI and admin messages (`program.*`, `facility.*`, `admit.*`, `errors.detail` and others) live in
`MessageResources_program.properties`, which Struts 2 never loaded. Those pages showed the bare value (for
example, only the facility name after "facility saved"). That bundle is now listed in `struts.xml`, so they show
their full sentences.

### 2.11 Consultation requests, consultation fax and specialist eData

These three issues predate the Struts 7 migration: the same request parameters were bound before it.

**Consultation request** (`EctConsultationFormRequest2Action`). It checked only `_con` write and then trusted the
posted `demographicNo` and `requestId`. Now:

| Submission | What is checked |
|---|---|
| New request (`Submit…`) | The posted patient, through `PatientAccessGuard`, plus `_con` write for that patient. |
| Update (`Update…`) and print preview of a saved request (`And Print Preview`) | The stored consultation is loaded by `requestId`; a posted `demographicNo` that is missing or differs from the stored one is refused; the user needs access to the stored patient and `_con` write for that patient. This happens before the old version is archived. |
| `…And Print Preview`, `…And Fax`, `…esend` | Only run on the consultation saved by `Submit` or `Update` in the same request; on their own they are refused. |
| Attachments and specialist | A posted eForm attachment, or (with `ENABLE_HEALTH_CARE_TEAM_IN_CONSULTATION_REQUESTS`) Health Care Team contact, that belongs to another patient is refused before anything is saved. Attached eForms are rendered by consultation id alone, so another patient's eForm would otherwise go out with the fax. |

`ConsultationPDFCreator` now prefers the checked `reqId` request attribute over a `reqId` parameter, so a second
parameter cannot swap in a different consultation for the PDF.

**Consultation fax** (`EctConsultationFormFax2Action`). It checked only `_con` read, then rendered and faxed the
consultation for the posted `requestId`/`demographicNo`. Now the consultation is loaded by `requestId`, the
patient is taken from it, a posted `demographicNo` that differs is refused, the user needs access to that patient
plus `_con` read for that patient, and sending needs `_fax` write (the same right `Fax2Action` requires). The
fax log line no longer contains the recipient's name and number.

**Specialist eData URL** (`EctConAddSpecialist2Action`, `EctConEditSpecialists2Action`, `SendingUtils`). The
server posts consultation requests, documents and lab results (encrypted HL7) to the specialist's eData URL.
Anyone with `_con` write could set it to any address, including the clinic's own network. Now:

- Changing the eData URL, OSCAR key, service key or service name needs `_admin` write. Other users see the URL
  and service name read-only, do not get the keys on the edit page, and can still edit the rest of the
  specialist.
- A new or changed URL must be `https`, without a user name or password, to a host listed in the new
  `oscar.properties` setting `consultation.edata.allowed_hosts` (comma-separated, exact host names). A refused
  URL is shown on the page and nothing is saved.
- `SendingUtils` checks the URL again before encrypting or logging anything, and the HTTP client resolves the
  host through `EDataUrlValidator`, which refuses loopback, private, link-local, carrier-grade NAT, unique-local
  IPv6, multicast and reserved addresses (also when embedded in IPv6) on every connection, so a DNS change after
  the check does not get through. Redirects are not followed.

**Before deploying:**

- A site that uses eData (OSCAR-to-OSCAR e-referral or "send lab/document to specialist") must list each
  receiving host in `consultation.edata.allowed_hosts`. With the setting empty, nothing is sent, and existing
  `http://` URLs stop working until an administrator changes them to `https://`.
- Users who fax consultations need `_fax` write (doctor and admin have it in the default roles). A custom role
  with `_con` but not `_fax` can no longer fax consultations.
- Only `_admin` write may change eData settings; a role with only `_admin.consult` can still manage specialists
  but not their eData fields.

## 3. Tests

New modern tests: `XmlSecurityUtilsTest`, `SafeDeserializationTest`, `AuditLogManagerCredentialsFileTest`,
`ActionPrivilegeCheckTest` (11 tests), and `PatientAccessGuardTest` (9 tests) for section 2.9, `TextArgsTest` (3 tests) for section 2.10,
and `EDataUrlValidatorTest` (49 tests), `ConsultationPatientAccessUnitTest` (11 tests) and `SpecialistEDataUnitTest` (6 tests)
for section 2.11. All pass.

| Suite | Before these fixes | After |
|---|---|---|
| Modern (JUnit 5) | 282 run, 2 failures, 7 errors | 302 run, 2 failures, 7 errors |
| Legacy (JUnit 4) | 3154 run, 8 failures | 3154 run, 8 failures |
| Section 2.11, modern | 305 run, 2 failures, 7 errors | 371 run, 2 failures, 7 errors |
| Section 2.11, legacy | 3154 run, 7 failures, 3 skipped | 3154 run, 7 failures, 3 skipped |

For section 2.11 the baseline is the `upgrade/java-25` head it branched from. Its runs used JDK 21 (bytecode release 21) and MariaDB 10.11.

The remaining failures are the known ones listed in `JAVA-25-TEST-GUIDE.md`; none is new.

## 4. Deployment check for MCEDT

After deploying, run one MCEDT download (or an HCV check) and watch the log. A `PKIX path building failed`
or `No subject alternative names` error means the route to EBS presents a certificate the JVM does not
trust; fix the proxy or import its CA, and use `MCEDT_ALLOW_ALL_SSL_CERTIFICATES=true` only in the meantime.

## 5. Action permission table

| Action | Security object (any of) | Right |
|---|---|---|
| `PMmodule/web/AllWaitingList2Action` | `_pmm,_pmm.programList,_pmm.caseManagement` | `r` |
| `PMmodule/web/ClientManager2Action` | `_pmm,_pmm.caseManagement` | `w` |
| `PMmodule/web/ClientSearchAction22Action` | `_pmm,_pmm.clientSearch` | `r` |
| `PMmodule/web/Home2Action` | `_pmm,_pmm.caseManagement,_pmm.clientSearch,_pmm.programList` | `r` |
| `PMmodule/web/ProviderInfo2Action` | `_pmm,_pmm.caseManagement` | `r` |
| `PMmodule/web/ProviderSearch2Action` | `_pmm,_pmm.caseManagement` | `r` |
| `PMmodule/web/VacancyClientMatch2Action` | `_pmm,_pmm_editProgram.vacancies` | `r` |
| `PMmodule/web/admin/AdminHome2Action` | `_admin,_admin.caisi,_pmm.programList,_pmm.staffList,_pmm.manageFacilities,_pmm_agencyList` | `r` |
| `PMmodule/web/admin/AgencyManager2Action` | `_admin,_admin.caisi,_pmm_agencyList` | `w` |
| `PMmodule/web/admin/DefaultRoleAccess2Action` | `_admin,_admin.caisi,_pmm.globalRoleAccess` | `w` |
| `PMmodule/web/admin/FacilityManager2Action` | `_admin,_admin.caisi,_pmm.manageFacilities` | `w` |
| `PMmodule/web/admin/ProgramManager2Action` | `_admin,_admin.caisi,_pmm.programList` | `w` |
| `PMmodule/web/admin/ProgramManagerView2Action` | `_admin,_admin.caisi,_pmm,_pmm.programList` | `r` |
| `PMmodule/web/admin/StaffManager2Action` | `_admin,_admin.caisi,_pmm.staffList` | `w` |
| `PMmodule/web/reports/ActivityReport2Action` | `_report,_admin.reporting,_pmm` | `r` |
| `PMmodule/web/reports/BasicReport2Action` | `_report,_admin.reporting,_pmm` | `r` |
| `PMmodule/web/reports/ClientListsReport2Action` | `_report,_admin.reporting,_pmm` | `r` |
| `admin/lookUpLists/LookupListManager2Action` | `_admin,_admin.lookupFieldEditor` | `w` |
| `admin/reports/SaveOnCallClinic2Action` | `_admin,_admin.reporting,_dashboardDisplay` | `w` |
| `appt/status/web/AppointmentStatus2Action` | `_admin,_admin.schedule` | `w` |
| `appt/web/AppointmentType2Action` | `_admin,_admin.schedule` | `w` |
| `billing/CA/ON/util/DisplayInvoiceLogo2Action` | `_billing,_admin,_admin.billing` | `r` |
| `billing/CA/ON/web/BillingONPayments2Action` | `_billing` | `w` |
| `billings/ca/bc/MSP/CreateBillingReport2Action` | `_billing,_admin,_admin.billing,_report,_admin.reporting` | `r` |
| `billings/ca/bc/MSP/GenTa2Action` | `_admin,_admin.billing` | `w` |
| `billings/ca/bc/administration/TeleplanCorrectionActionWCB2Action` | `_billing` | `w` |
| `billings/ca/bc/pageUtil/AddReferralDoc2Action` | `_admin,_admin.billing` | `w` |
| `billings/ca/bc/pageUtil/AssociateCodes2Action` | `_admin,_admin.billing` | `r` |
| `billings/ca/bc/pageUtil/Billing2Action` | `_billing` | `r` |
| `billings/ca/bc/pageUtil/BillingAddCode2Action` | `_admin,_admin.billing` | `w` |
| `billings/ca/bc/pageUtil/BillingCreateBilling2Action` | `_billing` | `w` |
| `billings/ca/bc/pageUtil/BillingEditCode2Action` | `_admin,_admin.billing` | `w` |
| `billings/ca/bc/pageUtil/BillingReProcessBill2Action` | `_billing` | `w` |
| `billings/ca/bc/pageUtil/BillingSaveBilling2Action` | `_billing` | `w` |
| `billings/ca/bc/pageUtil/BillingUpdateBilling2Action` | `_billing` | `w` |
| `billings/ca/bc/pageUtil/DeleteServiceCodeAssoc2Action` | `_admin,_admin.billing` | `w` |
| `billings/ca/bc/pageUtil/EditServiceCodeAssoc2Action` | `_admin,_admin.billing` | `w` |
| `billings/ca/bc/pageUtil/GenerateTeleplanFile2Action` | `_admin,_admin.billing` | `w` |
| `billings/ca/bc/pageUtil/ReceivePayment2Action` | `_billing` | `w` |
| `billings/ca/bc/pageUtil/SaveAssoc2Action` | `_admin,_admin.billing` | `w` |
| `billings/ca/bc/pageUtil/SaveBillingPreferences2Action` | `_billing,_admin,_admin.billing` | `w` |
| `billings/ca/bc/pageUtil/ShowServiceCodeAssocs2Action` | `_admin,_admin.billing` | `r` |
| `billings/ca/bc/pageUtil/SimulateTeleplanFile2Action` | `_admin,_admin.billing` | `r` |
| `billings/ca/bc/pageUtil/SupServiceCodeAssoc2Action` | `_admin,_admin.billing` | `w` |
| `billings/ca/bc/pageUtil/ViewBillingPreferences2Action` | `_billing,_admin,_admin.billing` | `r` |
| `billings/ca/bc/pageUtil/ViewReceivePayment2Action` | `_billing` | `r` |
| `billings/ca/bc/pageUtil/ViewWCB2Action` | `_billing` | `r` |
| `billings/ca/bc/pageUtil/WCBAction22Action` | `_billing` | `w` |
| `billings/ca/bc/quickbilling/QuickBillingBC2Action` | `_billing` | `w` |
| `billings/ca/bc/quickbilling/QuickBillingBCSave2Action` | `_billing` | `w` |
| `billings/ca/on/OHIP/ScheduleOfBenefitsUpdate2Action` | `_admin,_admin.billing` | `w` |
| `billings/ca/on/OHIP/ScheduleOfBenefitsUpload2Action` | `_admin,_admin.billing` | `w` |
| `billings/ca/on/administration/GstControl2Action` | `_admin,_admin.billing` | `w` |
| `billings/ca/on/pageUtil/BillingCorrection2Action` | `_billing` | `w` |
| `billings/ca/on/pageUtil/PatientEndYearStatement2Action` | `_billing` | `r` |
| `billings/ca/on/pageUtil/PaymentType2Action` | `_admin,_admin.billing` | `w` |
| `casemgmt/web/ArchiveView2Action` | `_casemgmt.notes` | `r` |
| `casemgmt/web/CaseManagementEntry2Action` | `_casemgmt.notes` | `r` |
| `casemgmt/web/ClientImage2Action` | `_demographic` | `w` |
| `casemgmt/web/ExtPrintRegistry2Action` | `_casemgmt.notes` | `r` |
| `casemgmt/web/NotePermissions2Action` | `_casemgmt.notes` | `u` |
| `casemgmt/web/OnCallQuestionnaire2Action` | `_casemgmt.notes` | `w` |
| `casemgmt/web/RegisterCppCode2Action` | `_casemgmt.issues` | `w` |
| `commn/web/BillingreferralEdit2Action` | `_admin,_admin.misc,_admin.billing` | `w` |
| `commn/web/ClinicManage2Action` | `_admin,_admin.misc` | `w` |
| `commn/web/CodeSearchService2Action` | `_eChart,_billing,_dxresearch` | `r` |
| `commn/web/DxresearchReport2Action` | `_report,_admin.reporting` | `r` |
| `commn/web/GroupPreference2Action` | `_admin,_admin.userAdmin` | `w` |
| `commn/web/IntegratorPush2Action` | `_admin,_admin.misc` | `w` |
| `commn/web/PageMonitoring2Action` | `_eChart,_demographic,_billing,_appointment` | `r` |
| `commn/web/PopulationReport2Action` | `_report,_admin.reporting` | `r` |
| `commn/web/Pregnancy2Action` | `_form` | `w` |
| `commn/web/PrintReferralLabel2Action` | `_billing,_demographic` | `r` |
| `commn/web/ProviderNotification2Action` | `_billing` | `r` |
| `commn/web/SearchDemographicAutoComplete2Action` | `_demographic` | `r` |
| `commn/web/SearchProviderAutoComplete2Action` | `_demographic,_appointment,_eChart` | `r` |
| `commn/web/SitesManage2Action` | `_admin,_admin.misc` | `w` |
| `contactRegistry/ProfessionalSpecialist2Action` | `_demographic` | `r` |
| `decisionSupport/web/DSGuideline2Action` | `_eChart` | `r` |
| `decisionSupport/web/TestActionW2Action` | `_admin` | `w` |
| `demographic/pageUtil/CihiExport2Action` | `_admin,_demographicExport` | `r` |
| `demographic/pageUtil/CihiExportPHC_VRS2Action` | `_admin,_demographicExport` | `r` |
| `demographic/pageUtil/RourkeExport2Action` | `_admin,_demographicExport` | `r` |
| `digitalsignature/DigitalSignature2Action` | `_eChart,_rx,_con,_eform,_form` | `w` |
| `documentManager/actions/SplitDocument2Action` | `_edoc` | `w` |
| `dxresearch/pageUtil/dxCodeSearchJSON2Action` | `_dxresearch,_eChart` | `r` |
| `eform/EformLogError2Action` | `_eform` | `r` |
| `email/action/EmailCompose2Action` | `_email` | `w` |
| `email/action/EmailSend2Action` | `_email` | `w` |
| `encounter/immunization/config/pageUtil/EctImmCreateImmunizationSetConfig2Action` | `_prevention,_eChart` | `w` |
| `encounter/immunization/config/pageUtil/EctImmCreateImmunizationSetInit2Action` | `_prevention,_eChart` | `w` |
| `encounter/immunization/config/pageUtil/EctImmDeleteImmunizationSet2Action` | `_prevention,_eChart` | `w` |
| `encounter/immunization/config/pageUtil/EctImmImmunizationSetDisplay2Action` | `_prevention,_eChart` | `r` |
| `encounter/immunization/config/pageUtil/EctImmInitConfig2Action` | `_prevention,_eChart` | `r` |
| `encounter/immunization/pageUtil/EctImmInitSchedule2Action` | `_prevention,_eChart` | `r` |
| `encounter/immunization/pageUtil/EctImmLoadConfig2Action` | `_prevention,_eChart` | `r` |
| `encounter/immunization/pageUtil/EctImmLoadSchedule2Action` | `_prevention,_eChart` | `r` |
| `encounter/oscarConsultationRequest/pageUtil/ConsultationClinicalData2Action` | `_con` | `r` |
| `encounter/oscarConsultationRequest/pageUtil/EConsult2Action` | `_con` | `r` |
| `encounter/oscarConsultationRequest/pageUtil/EctIncomingConsultation2Action` | `_con` | `r` |
| `encounter/oscarMeasurements/pageUtil/EctSelectMeasurementGroup2Action` | `_measurement,_admin.measurements,_eChart` | `r` |
| `encounter/oscarMeasurements/pageUtil/EctSetupAddMeasurementType2Action` | `_admin,_admin.measurements` | `w` |
| `encounter/oscarMeasurements/pageUtil/EctSetupAddMeasuringInstruction2Action` | `_admin,_admin.measurements` | `w` |
| `encounter/pageUtil/EctDisplayContacts2Action` | not checked: Inherits the patient-level _demographic check in EctDisplayAction.execute() | — |
| `encounter/pageUtil/EctDisplayEconsult2Action` | not checked: Inherits the patient-level _demographic check in EctDisplayAction.execute() | — |
| `encounter/pageUtil/EctDisplayIssues2Action` | not checked: Inherits the patient-level _demographic check in EctDisplayAction.execute() | — |
| `encounter/pageUtil/EctDisplayResolvedIssues2Action` | not checked: Inherits the patient-level _demographic check in EctDisplayAction.execute() | — |
| `encounter/pageUtil/EctInsertTemplate2Action` | `_eChart,_casemgmt.notes` | `r` |
| `encounter/pageUtil/EctViewAttachment2Action` | `_eChart` | `r` |
| `facility/FacilityManager2Action` | `_admin,_admin.caisi` | `w` |
| `flowsheet/Flowsheet2Action` | `_flowsheet,_measurement,_eChart` | `r` |
| `form/FrmBCAR20202Action` | `_form` | `w` |
| `form/pharmaForms/formBPMH/web/BpmhFormRetrieve2Action` | `_form` | `r` |
| `hospitalReportManager/HRMPreferences2Action` | `_admin,_admin.hrm,_hrm.administrator` | `w` |
| `hospitalReportManager/HRMStatementModify2Action` | `_admin,_admin.hrm,_hrm.administrator` | `w` |
| `hospitalReportManager/HRMUploadKey2Action` | `_admin,_admin.hrm,_hrm.administrator` | `w` |
| `integration/dhir/SubmitImmunization2Action` | `_prevention` | `w` |
| `integration/mcedt/Info2Action` | `_admin,_admin.billing` | `r` |
| `integration/mcedt/Resource2Action` | `_admin,_admin.billing` | `w` |
| `integration/mcedt/Update2Action` | `_admin,_admin.billing` | `w` |
| `integration/mcedt/Upload2Action` | `_admin,_admin.billing` | `w` |
| `integration/mcedt/mailbox/Download2Action` | `_admin,_admin.billing` | `r` |
| `integration/mcedt/mailbox/Info2Action` | `_admin,_admin.billing` | `r` |
| `integration/mcedt/mailbox/ReSubmit2Action` | `_admin,_admin.billing` | `w` |
| `integration/mcedt/mailbox/Resource2Action` | `_admin,_admin.billing` | `w` |
| `integration/mcedt/mailbox/Upload2Action` | `_admin,_admin.billing` | `w` |
| `integration/mcedt/mailbox/User2Action` | `_admin,_admin.billing` | `w` |
| `integration/mchcv/ValidateSwipeCard2Action` | `_demographic,_appointment` | `r` |
| `lab/pageUtil/ForwardingRules2Action` | `_lab,_admin,_admin.misc` | `w` |
| `login/Login2Action` | not checked: Login entry point; runs before a session exists | — |
| `login/LoginAgreement2Action` | not checked: Shown during login, before a full session exists | — |
| `login/Logout2Action` | not checked: Logout must work for every user | — |
| `login/SSOLogin2Action` | not checked: SSO login entry point; runs before a session exists | — |
| `login/ValidateMFA2Action` | not checked: MFA step of login; runs before a full session exists | — |
| `messenger/pageUtil/ImportDemographic2Action` | `_msg,_demographic` | `w` |
| `messenger/pageUtil/MsgAttachPDF2Action` | `_msg` | `w` |
| `messenger/pageUtil/MsgClearMessage2Action` | `_msg` | `w` |
| `messenger/pageUtil/MsgDoc2PDF2Action` | `_msg` | `w` |
| `messenger/pageUtil/MsgWriteToEncounter2Action` | `_msg,_casemgmt.notes` | `w` |
| `olis/OLISSearch2Action` | `_lab` | `r` |
| `olis/OLISUploadSimulationData2Action` | `_admin` | `w` |
| `prescript/pageUtil/RxAddReaction2Action` | `_allergy,_rx` | `w` |
| `prescript/pageUtil/RxClearPending2Action` | `_rx` | `w` |
| `prescript/pageUtil/RxManagePharmacy2Action` | `_rx` | `w` |
| `prescript/pageUtil/RxRxPageSizeInfo2Action` | `_rx` | `r` |
| `prescript/pageUtil/RxStash2Action` | `_rx` | `w` |
| `prescript/pageUtil/RxUpdateDrugref2Action` | `_admin,_rx` | `w` |
| `prescript/web/CopyFavorites2Action` | `_rx` | `w` |
| `printer/PrinterList2Action` | not checked: Lists configured printers only; no patient data; login is enforced by LoginFilter | — |
| `provider/web/CppPreferences2Action` | `_pref` | `w` |
| `provider/web/DisplayPersonalInfoAppointment2Action` | `_pref,_appointment` | `r` |
| `provider/web/DocumentDescriptionTemplate2Action` | `_pref,_edoc,_admin,_admin.document` | `w` |
| `provider/web/OlisPreferences2Action` | `_pref` | `w` |
| `provider/web/ProviderRxInteractionWarningLevel2Action` | `_pref,_rx` | `w` |
| `provider/web/ProviderView2Action` | `_pref,_appointment` | `w` |
| `provider/web/UserPreference2Action` | `_pref` | `w` |
| `providers/pageUtil/ProEditAddress2Action` | `_pref` | `w` |
| `providers/pageUtil/ProEditColour2Action` | `_pref` | `w` |
| `providers/pageUtil/ProEditFaxNum2Action` | `_pref` | `w` |
| `providers/pageUtil/ProEditPhoneNum2Action` | `_pref` | `w` |
| `providers/pageUtil/ProEditPrinter2Action` | `_pref` | `w` |
| `providers/pageUtil/ProEditSignature2Action` | `_pref` | `w` |
| `renal/web/Renal2Action` | `_eChart,_measurement` | `r` |
| `report/ClinicalReports/PageUtil/RemoveClinicalReportFromHistory2Action` | `_report,_admin.reporting` | `w` |
| `report/oscarMeasurements/pageUtil/RptSetupSelectCDMReport2Action` | `_report,_admin.reporting` | `r` |
| `report/pageUtil/PrintAppointmentReceipt2Action` | `_appointment,_billing` | `r` |
| `report/pageUtil/RptByExamplesAllFavorites2Action` | `_report,_admin.reporting` | `r` |
| `report/pageUtil/RptByExamplesFavorite2Action` | `_report,_admin.reporting` | `w` |
| `report/pageUtil/RptCreateDemographicSet2Action` | `_report,_admin.reporting` | `w` |
| `report/pageUtil/RptDemographQueryFavouriteDelete2Action` | `_report,_admin.reporting` | `w` |
| `report/pageUtil/RptDemographicReport2Action` | `_report,_admin.reporting` | `r` |
| `report/pageUtil/RptFluBilling2Action` | `_report,_admin.reporting` | `r` |
| `report/pageUtil/RptShowConsult2Action` | `_report,_admin.reporting,_con` | `r` |
| `report/pageUtil/RptViewAllQueryByExamples2Action` | `_report,_admin.reporting` | `r` |
| `report/pageUtil/printLabDaySheet2Action` | `_report,_admin.reporting,_lab` | `r` |
| `report/reportByTemplate/actions/ManageTemplates2Action` | `_admin,_admin.reporting` | `w` |
| `report/reportByTemplate/actions/RBTAddGroup2Action` | `_admin,_admin.reporting` | `w` |
| `report/reportByTemplate/actions/RBTAddToGroup2Action` | `_admin,_admin.reporting` | `w` |
| `report/reportByTemplate/actions/RBTDeleteGroup2Action` | `_admin,_admin.reporting` | `w` |
| `report/reportByTemplate/actions/RBTGetGroup2Action` | `_report,_admin,_admin.reporting` | `r` |
| `report/reportByTemplate/actions/RBTGetTemplatesInGroup2Action` | `_report,_admin,_admin.reporting` | `r` |
| `report/reportByTemplate/actions/RBTRemoveFromGroup2Action` | `_admin,_admin.reporting` | `w` |
| `rx/RxPrintPreview2Action` | `_rx` | `r` |
| `scratch/Scratch2Action` | `_appointment,_pref` | `w` |
| `security/MfaActions2Action` | not checked: MFA enrolment runs during login, before a full session exists | — |
| `util/OscarStatus2Action` | `_admin,_admin.misc` | `r` |
| `vaccine/VaccineProviderReport2Action` | `_report,_admin.reporting,_prevention` | `r` |
| `waitinglist/pageUtil/WLEditWaitingListName2Action` | `_admin,_admin.misc` | `w` |
| `waitinglist/pageUtil/WLSetupDisplayWaitingList2Action` | `_demographic` | `r` |
| `www/DefaultEncounterIssue2Action` | `_admin,_admin.caisi` | `w` |
| `www/OrganizationMessage2Action` | `_admin,_admin.facilityMessage` | `w` |
| `www/SystemMessage2Action` | `_admin,_admin.systemMessage` | `w` |
| `www/lookup/LookupTableList2Action` | `_admin,_admin.lookupFieldEditor` | `w` |
