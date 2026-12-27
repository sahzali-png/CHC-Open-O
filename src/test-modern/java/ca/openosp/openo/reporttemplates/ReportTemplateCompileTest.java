package ca.openosp.openo.reporttemplates;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Stream;

import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperReport;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Compiles every JasperReports template (.jrxml) shipped with OpenO EMR, the same way the application does at run
 * time with {@link JasperCompileManager#compileReport}. A template that fails here fails for users when they run the
 * report: for example when a library JasperReports needs at run time is missing from the build, or when a template
 * imports a class or calls a method that no longer exists.
 *
 * @since 2026-12-27
 */
@DisplayName("Report templates")
@Tag("unit")
@Tag("report")
class ReportTemplateCompileTest {

    /** Folders that hold report templates, relative to the project root (the working directory of the tests). */
    private static final List<Path> TEMPLATE_ROOTS = List.of(Paths.get("src/main/resources"), Paths.get("src/main/java"));

    /**
     * Finds every .jrxml file under the template folders.
     *
     * @return Stream&lt;Path&gt; the template files, sorted by path
     * @throws IOException if a folder cannot be read
     */
    static Stream<Path> templates() throws IOException {
        List<Path> found = new java.util.ArrayList<>();
        for (Path root : TEMPLATE_ROOTS) {
            try (Stream<Path> walk = Files.walk(root)) {
                walk.filter(p -> p.toString().endsWith(".jrxml")).forEach(found::add);
            }
        }
        return found.stream().sorted();
    }

    @Test
    void shouldFindTemplates_whenScanningSourceFolders() throws IOException {
        assertThat(templates().count()).isGreaterThanOrEqualTo(40);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("templates")
    void shouldCompileTemplate_whenLoadedLikeTheApplicationDoes(Path template) throws Exception {
        try (var in = Files.newInputStream(template)) {
            JasperReport report = JasperCompileManager.compileReport(in);
            assertThat(report).isNotNull();
        }
    }
}
