package ca.openosp.openo.app;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for {@link CsrfGuardScriptInjectionFilter#insertScript}, which adds the CSRFGuard script to pages.
 *
 * @since 2026-12-28
 */
@DisplayName("CsrfGuardScriptInjectionFilter")
@Tag("unit")
@Tag("security")
class CsrfGuardScriptInjectionFilterTest {

    private static final String PATH = "/oscar/csrfguard";
    private static final String TAG = "<script src=\"/oscar/csrfguard\"></script>";

    @Test
    void shouldInsertScriptBeforeHeadEnd_whenPageDoesNotLoadIt() {
        String page = "<html><head><title>x</title></head><body><form method=post></form></body></html>";
        assertThat(CsrfGuardScriptInjectionFilter.insertScript(page, PATH))
                .isEqualTo("<html><head><title>x</title>" + TAG + "</head><body><form method=post></form></body></html>");
    }

    @Test
    void shouldMatchHeadEndInAnyCase_whenTagIsUpperCase() {
        assertThat(CsrfGuardScriptInjectionFilter.insertScript("<HTML><HEAD></HEAD ></HTML>", PATH))
                .isEqualTo("<HTML><HEAD>" + TAG + "</HEAD ></HTML>");
    }

    @Test
    void shouldLeavePageUnchanged_whenItAlreadyLoadsTheScript() {
        String page = "<html><head><script src=\"/oscar/csrfguard\"></script></head><body></body></html>";
        assertThat(CsrfGuardScriptInjectionFilter.insertScript(page, PATH)).isSameAs(page);
        String withQuery = "<html><head><script type='text/javascript' src='/oscar/csrfguard?x=1'></script></head></html>";
        assertThat(CsrfGuardScriptInjectionFilter.insertScript(withQuery, PATH)).isSameAs(withQuery);
    }

    @Test
    void shouldLeaveFragmentUnchanged_whenThereIsNoHead() {
        String fragment = "<div id='tickler'><a href='x.do'>1</a></div>";
        assertThat(CsrfGuardScriptInjectionFilter.insertScript(fragment, PATH)).isSameAs(fragment);
        String script = "var url = '/oscar/demographic/x.do'; function f() { return 1; }";
        assertThat(CsrfGuardScriptInjectionFilter.insertScript(script, PATH)).isSameAs(script);
    }

    @Test
    void shouldTreatAsDocument_whenResponseStartsWithDoctypeHtmlOrHead() {
        assertThat(CsrfGuardScriptInjectionFilter.looksLikeDocument("<!DOCTYPE html><html>")).isTrue();
        assertThat(CsrfGuardScriptInjectionFilter.looksLikeDocument("\n\n  <html lang=en>")).isTrue();
        assertThat(CsrfGuardScriptInjectionFilter.looksLikeDocument("<!-- copyright -->\n<HEAD><title>")).isTrue();
    }

    @Test
    void shouldPassThrough_whenResponseIsFragmentOrScript() {
        assertThat(CsrfGuardScriptInjectionFilter.looksLikeDocument("<div class='x'>")).isFalse();
        assertThat(CsrfGuardScriptInjectionFilter.looksLikeDocument("<h1>title</h1>")).isFalse();
        assertThat(CsrfGuardScriptInjectionFilter.looksLikeDocument("var x = 1;")).isFalse();
        assertThat(CsrfGuardScriptInjectionFilter.looksLikeDocument("<tr><td>1</td></tr>")).isFalse();
    }

    @Test
    void shouldWaitForMoreText_whenStartIsNotDecidedYet() {
        assertThat(CsrfGuardScriptInjectionFilter.looksLikeDocument("")).isNull();
        assertThat(CsrfGuardScriptInjectionFilter.looksLikeDocument("   \n")).isNull();
        assertThat(CsrfGuardScriptInjectionFilter.looksLikeDocument("<!")).isNull();
        assertThat(CsrfGuardScriptInjectionFilter.looksLikeDocument("<!-- not closed")).isNull();
        assertThat(CsrfGuardScriptInjectionFilter.looksLikeDocument("<h")).isNull();
    }

    @Test
    void shouldInsertOnlyOnce_whenPageHasTwoHeadEnds() {
        String page = "<html><head></head><body><iframe srcdoc=\"<head></head>\"></iframe></body></html>";
        String result = CsrfGuardScriptInjectionFilter.insertScript(page, PATH);
        assertThat(result.split("csrfguard", -1)).hasSize(2);
        assertThat(result).startsWith("<html><head>" + TAG + "</head>");
    }
}
