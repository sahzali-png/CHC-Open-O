package ca.openosp.openo.sec;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Checks the filter order in {@code web.xml}. Struts' {@code StrutsPrepareAndExecuteFilter} runs an action itself
 * and does not pass the request on, so a filter mapped after it never sees a {@code .do} request. When Struts was
 * mapped near the top, the sign-in check, CSRF protection, the access audit and several other filters skipped every
 * action.
 *
 * @since 2026-12-28
 */
@DisplayName("web.xml filter order")
@Tag("unit")
@Tag("security")
class WebXmlFilterOrderTest {

    private static List<String> filterMappingNames() throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document doc = builder.parse(new File("src/main/webapp/WEB-INF/web.xml"));
        NodeList mappings = doc.getElementsByTagNameNS("*", "filter-mapping");
        if (mappings.getLength() == 0) {
            mappings = doc.getElementsByTagName("filter-mapping");
        }
        List<String> names = new ArrayList<>();
        for (int i = 0; i < mappings.getLength(); i++) {
            Element mapping = (Element) mappings.item(i);
            NodeList name = mapping.getElementsByTagNameNS("*", "filter-name");
            if (name.getLength() == 0) {
                name = mapping.getElementsByTagName("filter-name");
            }
            names.add(name.item(0).getTextContent().trim());
        }
        return names;
    }

    @Test
    void shouldMapStrutsLast_soEveryOtherFilterSeesActions() throws Exception {
        List<String> names = filterMappingNames();
        assertThat(names).contains("struts2", "LoginFilter", "CSRFGuard");
        assertThat(names.get(names.size() - 1)).isEqualTo("struts2");
        assertThat(names.stream().filter("struts2"::equals).count()).isEqualTo(1);
    }

    @Test
    void shouldMapSecurityFiltersBeforeStruts() throws Exception {
        List<String> names = filterMappingNames();
        int struts = names.indexOf("struts2");
        for (String filter : List.of("LoginFilter", "CSRFGuard", "UserActivityFilter", "PMMFilter", "DbConnectionFilter",
                "ClickjackFilterSameOrigin")) {
            assertThat(names.indexOf(filter)).as(filter).isGreaterThanOrEqualTo(0).isLessThan(struts);
        }
    }
}
