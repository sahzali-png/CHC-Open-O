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

import ca.openosp.OscarProperties;
import ca.openosp.openo.filters.OscarBaseFilter;
import ca.openosp.openo.utility.MiscUtils;
import org.apache.commons.fileupload2.core.DiskFileItem;
import org.apache.commons.fileupload2.core.FileUploadException;
import org.apache.commons.fileupload2.jakarta.servlet6.JakartaServletDiskFileUpload;
import org.apache.commons.fileupload2.jakarta.servlet6.JakartaServletFileUpload;
import org.owasp.csrfguard.CsrfGuard;
import org.owasp.csrfguard.CsrfValidator;
import org.owasp.csrfguard.action.IAction;
import org.owasp.csrfguard.http.InterceptRedirectResponse;
import org.owasp.csrfguard.session.LogicalSession;
import org.owasp.csrfguard.token.storage.LogicalSessionExtractor;
import org.owasp.csrfguard.token.transferobject.TokenTO;
import org.owasp.csrfguard.util.CsrfGuardUtils;

import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;

/**
 * CSRF protection filter for OpenO EMR, built on OWASP CSRFGuard 4.
 *
 * <p>It follows CSRFGuard's own {@code CsrfGuardFilter} and adds two things:</p>
 * <ul>
 *   <li>multipart/form-data requests: the token is read from the form fields of the cached request body, so the
 *       body can still be read by the upload code further down the chain;</li>
 *   <li>the {@code csrf_do_redirect} property: unless it is set, the Redirect action is removed and requests
 *       that fail validation still continue down the chain (the failure is logged by CSRFGuard's Log action).</li>
 * </ul>
 *
 * <p>Rewritten for CSRFGuard 4, which replaced the session-attribute token handling that the previous version
 * reimplemented with its token service and logical sessions.</p>
 *
 * @since 2025-08-29
 */
public class OscarCsrfGuardFilter extends OscarBaseFilter {

    private FilterConfig filterConfig = null;

    @Override
    public void destroy() {
        filterConfig = null;
    }

    @Override
    public void init(@SuppressWarnings("hiding") FilterConfig filterConfig) throws ServletException {
        this.filterConfig = filterConfig;
    }

    @Override
    public void doFilterInternal(ServletRequest request, ServletResponse response, FilterChain filterChain) throws IOException, ServletException {
        CsrfGuard csrfGuard = CsrfGuard.getInstance();

        // The short circuit to disable CSRF protection may be set.
        if (!csrfGuard.isEnabled()) {
            filterChain.doFilter(request, response);
            return;
        }

        if (!(request instanceof HttpServletRequest) || !(response instanceof HttpServletResponse)) {
            filterConfig.getServletContext().log(String.format("[WARNING] CsrfGuard does not know how to work with requests of class %s ", request.getClass().getName()));
            filterChain.doFilter(request, response);
            return;
        }

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpServletResponse = (HttpServletResponse) response;
        if (!CsrfGuardUtils.isPermittedUserAgent(httpRequest, httpServletResponse, csrfGuard)) {
            return;
        }

        LogicalSessionExtractor sessionExtractor = csrfGuard.getLogicalSessionExtractor();
        LogicalSession logicalSession = sessionExtractor.extract(httpRequest);

        // With no session and no validation of sessionless requests (mainly authenticated SOAP or REST uploads),
        // there is nothing to check.
        if (logicalSession == null && !csrfGuard.isValidateWhenNoSessionExists()) {
            filterChain.doFilter(httpRequest, response);
            return;
        }

        MiscUtils.getLogger().debug(String.format("CsrfGuard Filter analyzing request %s", httpRequest.getRequestURI()));

        // Default to not redirect unless csrf_do_redirect is set.
        boolean doRedirect = false;
        if (OscarProperties.getInstance().getProperty("csrf_do_redirect") != null) {
            doRedirect = OscarProperties.getInstance().isPropertyActive("csrf_do_redirect");
        }
        if (!doRedirect) {
            removeRedirectAction(csrfGuard);
        }

        InterceptRedirectResponse httpResponse = new InterceptRedirectResponse(httpServletResponse, httpRequest, csrfGuard);

        if (logicalSession == null && csrfGuard.isUseNewTokenLandingPage()) {
            LogicalSession created = sessionExtractor.extractOrCreate(httpRequest);
            csrfGuard.writeLandingPage(httpResponse, created.getKey());
            return;
        }

        HttpServletRequest requestToValidate = httpRequest;
        HttpServletRequest requestToForward = httpRequest;
        if (JakartaServletFileUpload.isMultipartContent(httpRequest)) {
            MultiReadHttpServletRequest multiReadRequest = new MultiReadHttpServletRequest(httpRequest);
            requestToValidate = new MultipartTokenRequest(multiReadRequest, csrfGuard.getTokenName());
            requestToForward = multiReadRequest;
        }

        if (new CsrfValidator().isValid(requestToValidate, httpResponse)) {
            filterChain.doFilter(requestToForward, httpResponse);
        } else {
            MiscUtils.getLogger().warn("CSRF token validation failed for a request to " + httpRequest.getRequestURI());
            if (!doRedirect) {
                filterChain.doFilter(requestToForward, httpResponse);
            }
        }

        // Make sure the session has tokens for the next request, as CsrfGuardFilter does.
        LogicalSession current = logicalSession != null ? logicalSession : sessionExtractor.extract(httpRequest);
        if (current != null) {
            String requestURI = httpRequest.getRequestURI();
            String token = csrfGuard.getTokenService().generateTokensIfAbsent(current.getKey(), httpRequest.getMethod(), requestURI);
            if (!httpResponse.isCommitted()) {
                CsrfGuardUtils.addResponseTokenHeader(csrfGuard, httpRequest, httpResponse, new TokenTO(Collections.singletonMap(requestURI, token)));
            }
        }
    }

    private static void removeRedirectAction(CsrfGuard csrfGuard) {
        IAction redirectAction = null;
        for (IAction action : csrfGuard.getActions()) {
            if ("Redirect".equals(action.getName())) {
                redirectAction = action;
                break;
            }
        }
        if (redirectAction != null) {
            csrfGuard.getActions().remove(redirectAction);
        }
    }

    /**
     * Request view used only for token validation of multipart/form-data requests: it returns the CSRF token
     * from the multipart form fields, which {@code getParameter} does not see.
     */
    private static final class MultipartTokenRequest extends HttpServletRequestWrapper {

        private final String tokenName;
        private String token;
        private boolean parsed;

        MultipartTokenRequest(MultiReadHttpServletRequest request, String tokenName) {
            super(request);
            this.tokenName = tokenName;
        }

        @Override
        public String getParameter(String name) {
            String value = super.getParameter(name);
            if (value == null && tokenName.equals(name)) {
                value = multipartToken();
            }
            return value;
        }

        private String multipartToken() {
            if (!parsed) {
                parsed = true;
                try {
                    JakartaServletDiskFileUpload upload = new JakartaServletDiskFileUpload();
                    for (DiskFileItem item : upload.parseRequest((HttpServletRequest) getRequest())) {
                        if (item.isFormField() && tokenName.equals(item.getFieldName())) {
                            token = item.getString(StandardCharsets.UTF_8);
                        }
                        item.delete();
                    }
                } catch (FileUploadException e) {
                    MiscUtils.getLogger().warn("Unable to read the CSRF token from a multipart request", e);
                } catch (IOException e) {
                    MiscUtils.getLogger().warn("Unable to read the CSRF token from a multipart request", e);
                }
            }
            return token;
        }
    }
}
