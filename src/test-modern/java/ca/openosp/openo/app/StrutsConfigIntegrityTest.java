/**
 * Copyright (c) 2026. OpenO EMR. All Rights Reserved.
 * This software is published under the GPL GNU General Public License.
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU General Public License
 * as published by the Free Software Foundation; either version 2
 * of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 59 Temple Place - Suite 330, Boston, MA 02111-1307, USA.
 */
package ca.openosp.openo.app;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/**
 * Checks that {@code struts.xml} only maps to things that exist: every class it names is on the
 * classpath, and every page a result forwards or redirects to is in the web application.
 *
 * <p>Mappings to missing classes or pages fail only when a user follows the link, so they went
 * unnoticed. Pages that are still linked but have never been in this repository are listed in
 * {@link #KNOWN_MISSING_PAGES}; the test also fails when one of them is added, so that the list is
 * shortened with it.</p>
 *
 * @since 2027-01-02
 */
@Tag("unit")
@Tag("config")
@DisplayName("struts.xml integrity")
class StrutsConfigIntegrityTest {

    private static final Path WEBAPP = Paths.get("src/main/webapp");
    private static final Path STRUTS_XML = WEBAPP.resolve("WEB-INF/classes/struts.xml");
    private static final Path WEB_XML = WEBAPP.resolve("WEB-INF/web.xml");

    /**
     * Result pages that actions still return but that are not in this repository (program
     * management and its lookup and report pages, and the pregnancy episode pages). They were
     * already missing at the start of this repository's history.
     */
    private static final Set<String> KNOWN_MISSING_PAGES = Set.of(
            "/PMmodule/ProviderSearch.jsp",
            "/PMmodule/ClientManager/ProgramSearch.jsp",
            "/PMmodule/ClientManager/links.jsp",
            "/PMmodule/ClientManager/view_referral.jsp",
            "/PMmodule/ClientManager/view_admission.jsp",
            "/PMmodule/GeneralFormsReport.jsp",
            "/PMmodule/lookup/LookupList.jsp",
            "/PMmodule/lookup/LookupTableList.jsp",
            "/PMmodule/lookup/LookupCodeList.jsp",
            "/PMmodule/lookup/LookupCodeEdit.jsp",
            "/PMmodule/reports/ActivityReportForm.jsp",
            "/PMmodule/reports/ActivityReport.jsp",
            "/PMmodule/reports/BasicReport.jsp",
            "/PMmodule/reports/ClientListsReportForm.jsp",
            "/PMmodule/reports/ClientListsReport.jsp",
            "/PMmodule/vaccine/vaccine_provider_report.jsp",
            "/pregnancy/list.jsp",
            "/pregnancy/success.jsp",
            "/pregnancy/complete.jsp");

    private static Document struts;
    private static Set<String> servletPatterns;

    @BeforeAll
    static void parse() throws Exception {
        struts = parseWithoutDtd(STRUTS_XML);
        servletPatterns = new TreeSet<>();
        NodeList patterns = parseWithoutDtd(WEB_XML).getElementsByTagName("url-pattern");
        for (int i = 0; i < patterns.getLength(); i++) {
            servletPatterns.add(patterns.item(i).getTextContent().trim());
        }
    }

    @Test
    @DisplayName("should name only classes that exist")
    void shouldNameOnlyExistingClasses() {
        List<String> missing = new ArrayList<>();
        for (String tag : List.of("action", "interceptor", "bean", "result-type")) {
            NodeList nodes = struts.getElementsByTagName(tag);
            for (int i = 0; i < nodes.getLength(); i++) {
                Element element = (Element) nodes.item(i);
                String className = element.getAttribute("class");
                if (className.isEmpty()) {
                    continue;
                }
                // Look the class file up instead of loading it, so no static initialiser runs
                String resource = className.replace('.', '/') + ".class";
                if (getClass().getClassLoader().getResource(resource) == null) {
                    missing.add(tag + " " + element.getAttribute("name") + " -> " + className);
                }
            }
        }
        assertThat(missing).as("struts.xml names classes that do not exist").isEmpty();
    }

    @Test
    @DisplayName("should forward only to pages that exist")
    void shouldForwardOnlyToExistingPages() {
        List<String> missing = new ArrayList<>();
        for (Element result : pageResults()) {
            String page = pagePath(result);
            // A folder is a valid target: the container serves its welcome file
            if (!KNOWN_MISSING_PAGES.contains(page) && !Files.exists(WEBAPP.resolve(page.substring(1)))) {
                missing.add(owner(result) + " [" + resultName(result) + "] -> " + page);
            }
        }
        assertThat(missing).as("struts.xml results forward to pages that do not exist").isEmpty();
    }

    @Test
    @DisplayName("should keep the known-missing page list up to date")
    void shouldListOnlyPagesThatAreStillMissing() {
        Set<String> referenced = new TreeSet<>();
        for (Element result : pageResults()) {
            referenced.add(pagePath(result));
        }
        for (String page : KNOWN_MISSING_PAGES) {
            assertThat(Files.exists(WEBAPP.resolve(page.substring(1))))
                    .as("%s now exists: remove it from KNOWN_MISSING_PAGES", page).isFalse();
            assertThat(referenced)
                    .as("%s is no longer a result: remove it from KNOWN_MISSING_PAGES", page).contains(page);
        }
    }

    /**
     * Returns the dispatcher and redirect results whose target is a fixed page in this web
     * application (not an action, an expression, a servlet or another application's path).
     */
    private static List<Element> pageResults() {
        List<Element> results = new ArrayList<>();
        NodeList nodes = struts.getElementsByTagName("result");
        for (int i = 0; i < nodes.getLength(); i++) {
            Element result = (Element) nodes.item(i);
            String type = result.getAttribute("type");
            if (!type.isEmpty() && !"dispatcher".equals(type) && !"redirect".equals(type)) {
                continue;
            }
            if (result.getElementsByTagName("param").getLength() > 0) {
                continue;
            }
            String page = pagePath(result);
            if (!page.startsWith("/") || page.contains("${") || page.endsWith(".do")
                    || page.startsWith("/oscar") || servletPatterns.contains(page)) {
                continue;
            }
            results.add(result);
        }
        return results;
    }

    private static String pagePath(Element result) {
        String target = result.getTextContent().trim();
        int cut = target.indexOf('?');
        return cut < 0 ? target : target.substring(0, cut);
    }

    private static String resultName(Element result) {
        return result.getAttribute("name").isEmpty() ? "success" : result.getAttribute("name");
    }

    private static String owner(Element result) {
        return result.getParentNode() instanceof Element parent && !parent.getAttribute("name").isEmpty()
                ? parent.getAttribute("name") : "global";
    }

    private static Document parseWithoutDtd(Path file) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setExpandEntityReferences(false);
        DocumentBuilder builder = factory.newDocumentBuilder();
        return builder.parse(file.toFile());
    }
}
