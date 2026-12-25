package ca.openosp.openo.test.security;

import ca.openosp.openo.utility.XmlSecurityUtils;
import org.jdom2.input.SAXBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.w3c.dom.Document;
import org.xml.sax.Attributes;
import org.xml.sax.helpers.DefaultHandler;

import java.io.ByteArrayInputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Checks that the parsers from {@link XmlSecurityUtils} never read external entities (XXE),
 * while ordinary XML, including XML with an inline DOCTYPE, still parses.
 *
 * @since 2026-12-25
 */
@DisplayName("XmlSecurityUtils XXE protection")
@Tag("unit")
@Tag("fast")
@Tag("security")
class XmlSecurityUtilsTest {

    private static final String SECRET = "TOP-SECRET-FILE-CONTENT";

    @TempDir
    Path tempDir;

    private String xxePayload;

    @BeforeEach
    void setUp() throws Exception {
        Path secret = tempDir.resolve("secret.txt");
        Files.write(secret, SECRET.getBytes(StandardCharsets.UTF_8));
        xxePayload = "<?xml version=\"1.0\"?>"
                + "<!DOCTYPE root [<!ENTITY xxe SYSTEM \"" + secret.toUri() + "\">]>"
                + "<root>&xxe;</root>";
    }

    @Test
    @DisplayName("should not read an external entity when parsing with the DOM factory")
    void shouldNotReadExternalEntity_whenParsingWithDomFactory() {
        Throwable thrown = catchThrowable(() -> {
            Document doc = XmlSecurityUtils.newDocumentBuilderFactory().newDocumentBuilder()
                    .parse(new ByteArrayInputStream(xxePayload.getBytes(StandardCharsets.UTF_8)));
            assertThat(doc.getDocumentElement().getTextContent()).doesNotContain(SECRET);
        });
        assertThat(thrown == null || !String.valueOf(thrown.getMessage()).contains(SECRET)).isTrue();
    }

    @Test
    @DisplayName("should not read an external entity when parsing with the SAX factory")
    void shouldNotReadExternalEntity_whenParsingWithSaxFactory() {
        StringBuilder text = new StringBuilder();
        catchThrowable(() -> XmlSecurityUtils.newSAXParserFactory().newSAXParser()
                .parse(new ByteArrayInputStream(xxePayload.getBytes(StandardCharsets.UTF_8)), new DefaultHandler() {
                    @Override
                    public void characters(char[] ch, int start, int length) {
                        text.append(ch, start, length);
                    }
                }));
        assertThat(text.toString()).doesNotContain(SECRET);
    }

    @Test
    @DisplayName("should not read an external entity when parsing with the JDOM builder")
    void shouldNotReadExternalEntity_whenParsingWithJdomBuilder() {
        SAXBuilder builder = XmlSecurityUtils.newSAXBuilder();
        StringBuilder text = new StringBuilder();
        catchThrowable(() -> text.append(builder.build(new StringReader(xxePayload)).getRootElement().getValue()));
        assertThat(text.toString()).doesNotContain(SECRET);
    }

    @Test
    @DisplayName("should parse ordinary XML with an inline DOCTYPE")
    void shouldParseXml_whenDocumentHasInlineDoctype() throws Exception {
        String xml = "<?xml version=\"1.0\"?><!DOCTYPE config [<!ELEMENT config ANY>]>"
                + "<config><item name=\"a\">value</item></config>";

        Document dom = XmlSecurityUtils.newDocumentBuilderFactory().newDocumentBuilder()
                .parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
        String jdomValue = XmlSecurityUtils.newSAXBuilder().build(new StringReader(xml)).getRootElement()
                .getChild("item").getAttributeValue("name");
        StringBuilder saxElements = new StringBuilder();
        XmlSecurityUtils.newSAXParserFactory().newSAXParser()
                .parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)), new DefaultHandler() {
                    @Override
                    public void startElement(String uri, String localName, String qName, Attributes attributes) {
                        saxElements.append(qName).append(' ');
                    }
                });

        assertThat(dom.getDocumentElement().getTextContent()).isEqualTo("value");
        assertThat(jdomValue).isEqualTo("a");
        assertThat(saxElements.toString().trim()).isEqualTo("config item");
    }
}
