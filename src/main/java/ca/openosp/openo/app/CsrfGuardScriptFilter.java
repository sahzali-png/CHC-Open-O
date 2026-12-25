//CHECKSTYLE:OFF
/**
 * Copyright (c) 2001-2002. Department of Family Medicine, McMaster University. All Rights Reserved.
 * This software is published under the GPL GNU General Public License.
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU General Public License
 * as published by the Free Software Foundation; either version 2
 * of the License, or (at your option) any later version.
 * <p>
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 * <p>
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 59 Temple Place - Suite 330, Boston, MA 02111-1307, USA.
 * <p>
 * This software was written for the
 * Department of Family Medicine
 * McMaster University
 * Hamilton
 * Ontario, Canada
 */
package ca.openosp.openo.app;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Stops other sites from loading the CSRFGuard script ({@code /csrfguard}).
 *
 * <p>CSRFGuard 4 writes the session's CSRF token into the script it serves. A page on another site could include
 * that script with a {@code <script>} tag, which browsers allow across origins, and read the token. CSRFGuard's
 * own referer check lets a request with no Referer through, and a page can drop its Referer on purpose. This
 * filter adds two defences:</p>
 * <ul>
 *   <li>It refuses the request (403) when the browser's {@code Sec-Fetch-Site} header says it came from another
 *       site, and, from a browser that does not send that header, when no Referer is sent either.</li>
 *   <li>It sends {@code Cross-Origin-Resource-Policy: same-origin}, so browsers refuse to hand the script to a page
 *       on another origin.</li>
 * </ul>
 *
 * <p>{@code Sec-Fetch-Site} values {@code same-origin} and {@code none} (typed into the address bar) are allowed.
 * Requests from this application's own pages are {@code same-origin}.</p>
 *
 * @since 2026-12-25
 */
public class CsrfGuardScriptFilter implements Filter {

    /**
     * No configuration is read.
     *
     * @param filterConfig FilterConfig the filter configuration
     */
    @Override
    public void init(FilterConfig filterConfig) {
    }

    /**
     * Refuses cross-site loads of the script and marks the response same-origin only.
     *
     * @param request ServletRequest the request
     * @param response ServletResponse the response
     * @param chain FilterChain the rest of the chain
     * @throws IOException if writing the response fails
     * @throws ServletException if a later filter or the servlet fails
     */
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        if (!isSameSite(httpRequest)) {
            httpResponse.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        httpResponse.setHeader("Cross-Origin-Resource-Policy", "same-origin");
        chain.doFilter(request, response);
    }

    /**
     * Whether the request comes from this application's own pages.
     *
     * @param request HttpServletRequest the request
     * @return boolean true if the browser marks it same-origin (or a direct visit), or, from a browser that does not
     *     send {@code Sec-Fetch-Site}, if it carries a Referer (whose domain CSRFGuard then checks)
     */
    static boolean isSameSite(HttpServletRequest request) {
        String fetchSite = request.getHeader("Sec-Fetch-Site");
        if (fetchSite != null) {
            return "same-origin".equalsIgnoreCase(fetchSite) || "none".equalsIgnoreCase(fetchSite);
        }
        String referer = request.getHeader("Referer");
        return referer != null && !referer.isEmpty();
    }

    /**
     * Nothing to release.
     */
    @Override
    public void destroy() {
    }
}
