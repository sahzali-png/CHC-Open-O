package ca.openosp.openo.sec;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for how {@link LoginFilter} decides that a request may pass without a signed-in session.
 * The decision must use the path Tomcat resolved, not the raw request URI, so that
 * {@code /oscar/mfa/../admin/admin.jsp} is not taken for an exempt {@code /mfa/} page.
 *
 * @since 2026-12-27
 */
@DisplayName("LoginFilter exemptions")
@Tag("unit")
@Tag("security")
class LoginFilterExemptionTest {

    private final LoginFilter filter = new LoginFilter();

    private HttpServletRequest request(String rawUri, String servletPath, String pathInfo) {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getContextPath()).thenReturn("/oscar");
        when(request.getRequestURI()).thenReturn(rawUri);
        when(request.getServletPath()).thenReturn(servletPath);
        when(request.getPathInfo()).thenReturn(pathInfo);
        // no session: the user has not signed in
        when(request.getSession(false)).thenReturn(null);
        return request;
    }

    @Test
    void shouldRedirectToSignIn_whenRawUriTraversesOutOfAnExemptFolder() throws Exception {
        HttpServletRequest request = request("/oscar/mfa/../admin/admin.jsp", "/admin/admin.jsp", null);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);

        filter.doFilterInternal(request, response, chain);

        verify(response).sendRedirect("/oscar/logout.jsp");
        verify(chain, never()).doFilter(request, response);
    }

    @Test
    void shouldRedirectToSignIn_whenPathParameterHidesTraversal() throws Exception {
        HttpServletRequest request = request("/oscar/ws/..;/tickler/ticklerMain.jsp", "/tickler/ticklerMain.jsp", null);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);

        filter.doFilterInternal(request, response, chain);

        verify(response).sendRedirect("/oscar/logout.jsp");
        verify(chain, never()).doFilter(request, response);
    }

    @Test
    void shouldStillCheckSignIn_whenRawUriTraversesOutOfTheOpsFolder() throws Exception {
        // OscarBaseFilter skips its filters for /ops/; the raw URI must not trigger that skip
        HttpServletRequest request = request("/oscar/ops/../admin/admin.jsp", "/admin/admin.jsp", null);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        verify(response).sendRedirect("/oscar/logout.jsp");
        verify(chain, never()).doFilter(request, response);
    }

    @Test
    void shouldSkipFilter_whenRequestIsForTheOpsService() throws Exception {
        HttpServletRequest request = request("/oscar/ops/status", "/ops", "/status");
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        verify(response, never()).sendRedirect("/oscar/logout.jsp");
    }

    @Test
    void shouldLetExemptPageThrough_whenNotSignedIn() throws Exception {
        HttpServletRequest request = request("/oscar/mfa/mfa_handler.jsp", "/mfa/mfa_handler.jsp", null);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);

        filter.doFilterInternal(request, response, chain);

        verify(chain).doFilter(request, response);
        verify(response, never()).sendRedirect("/oscar/logout.jsp");
    }

    @Test
    void shouldLetLogoutActionThrough_whenNotSignedIn() throws Exception {
        // logout.jsp redirects to logout.do; sending logout.do back to logout.jsp looped forever
        HttpServletRequest request = request("/oscar/logout.do", "/logout.do", null);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);

        filter.doFilterInternal(request, response, chain);

        verify(chain).doFilter(request, response);
        verify(response, never()).sendRedirect("/oscar/logout.jsp");
    }

    @Test
    void shouldLetMfaPageStylesheetThrough_whenNotSignedIn() throws Exception {
        HttpServletRequest request = request("/oscar/library/bootstrap/5.0.2/css/bootstrap.min.css",
                "/library/bootstrap/5.0.2/css/bootstrap.min.css", null);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);

        filter.doFilterInternal(request, response, chain);

        verify(chain).doFilter(request, response);
    }

    @Test
    void shouldJoinServletPathAndPathInfo_whenBuildingNormalisedPath() {
        assertThat(LoginFilter.normalisedPath(request("/oscar/ws/rs/x", "/ws", "/rs/x"))).isEqualTo("/ws/rs/x");
        assertThat(LoginFilter.normalisedPath(request("/oscar/login.do", "/login.do", null))).isEqualTo("/login.do");
    }
}
