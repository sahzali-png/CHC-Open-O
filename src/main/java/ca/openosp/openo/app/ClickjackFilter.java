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
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Sets the {@code X-Frame-Options} response header to stop other sites from framing OpenO EMR pages
 * (clickjacking).
 *
 * <p>Replaces {@code org.owasp.esapi.filters.ClickjackFilter}, which only exists for {@code javax.servlet}; this
 * was the only part of ESAPI the application used. It takes the same {@code mode} init parameter:
 * {@code DENY} or {@code SAMEORIGIN} (the default).</p>
 *
 * @since 2026-12-25
 */
public class ClickjackFilter implements Filter {

    private String mode = "SAMEORIGIN";

    /**
     * Reads the {@code mode} init parameter.
     *
     * @param filterConfig FilterConfig the filter configuration
     * @throws ServletException if the mode is neither DENY nor SAMEORIGIN
     */
    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        String configured = filterConfig.getInitParameter("mode");
        if (configured != null) {
            String value = configured.trim().toUpperCase(java.util.Locale.ROOT);
            if (!"DENY".equals(value) && !"SAMEORIGIN".equals(value)) {
                throw new ServletException("ClickjackFilter mode must be DENY or SAMEORIGIN");
            }
            mode = value;
        }
    }

    /**
     * Adds the header and continues the chain.
     *
     * @param request  ServletRequest the request
     * @param response ServletResponse the response
     * @param chain    FilterChain the rest of the chain
     * @throws IOException      if a later filter or the servlet fails
     * @throws ServletException if a later filter or the servlet fails
     */
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {
        if (response instanceof HttpServletResponse) {
            ((HttpServletResponse) response).setHeader("X-Frame-Options", mode);
        }
        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {
        // nothing to release
    }
}
