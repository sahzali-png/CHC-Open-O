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

import java.io.IOException;
import java.io.PrintWriter;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;

/**
 * Adds the CSRFGuard script ({@code /csrfguard}) to every HTML page that does not load it already.
 *
 * <p>The script puts the CSRF token into the page's forms and into its XMLHttpRequest and {@code fetch} requests.
 * Only a few dozen JSPs included it themselves, so most pages, the eChart among them, posted without a token.</p>
 *
 * <p>The response is streamed. Only the start of an HTML document (one that begins with {@code <!doctype},
 * {@code <html} or {@code <head}, after white space and comments) is held, until {@code </head>} (or, failing that,
 * {@code <body}) is written; the script tag goes there unless the page already loads the script. Everything else
 * passes straight through: AJAX requests, responses that are not {@code text/html} when the writer is asked for,
 * output written as bytes, fragments and JavaScript that some JSPs serve as HTML. Nothing is held past the head, so
 * forwards and includes, after which the container finishes the response itself, lose nothing.</p>
 *
 * @since 2026-12-28
 */
public class CsrfGuardScriptInjectionFilter implements Filter {

    /** Matches the closing head tag, any case. */
    private static final Pattern HEAD_END = Pattern.compile("</head\\s*>", Pattern.CASE_INSENSITIVE);

    /** Matches a script tag that already loads the CSRFGuard script. */
    private static final Pattern HAS_SCRIPT = Pattern.compile("<script[^>]*src=[\"'][^\"']*/csrfguard[\"'?]",
            Pattern.CASE_INSENSITIVE);

    @Override
    public void init(FilterConfig filterConfig) {
        // no configuration
    }

    @Override
    public void destroy() {
        // nothing to release
    }

    /**
     * Wraps HTML responses of non-AJAX requests so the script can be inserted once the page is complete.
     *
     * @param request ServletRequest the request
     * @param response ServletResponse the response
     * @param chain FilterChain the rest of the chain
     * @throws IOException if writing the response fails
     * @throws ServletException if a later filter or the page fails
     */
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (!(request instanceof HttpServletRequest) || !(response instanceof HttpServletResponse)
                || isAjax((HttpServletRequest) request)) {
            chain.doFilter(request, response);
            return;
        }
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HoldingResponse holding = new HoldingResponse((HttpServletResponse) response,
                httpRequest.getContextPath() + "/csrfguard");
        chain.doFilter(request, holding);
        holding.finish();
    }

    private static boolean isAjax(HttpServletRequest request) {
        String requestedWith = request.getHeader("X-Requested-With");
        return requestedWith != null && !requestedWith.isEmpty();
    }

    /**
     * Inserts the script tag before {@code </head>} when the page is a whole document without it.
     *
     * @param html String the page
     * @param scriptPath String the context-relative address of the CSRFGuard script
     * @return String the page, changed only if the script tag was added
     */
    static String insertScript(String html, String scriptPath) {
        if (HAS_SCRIPT.matcher(html).find()) {
            return html;
        }
        Matcher head = HEAD_END.matcher(html);
        if (!head.find()) {
            return html;
        }
        String tag = "<script src=\"" + scriptPath + "\"></script>";
        return html.substring(0, head.start()) + tag + html.substring(head.start());
    }

    private static boolean isHtml(String contentType) {
        return contentType != null && contentType.toLowerCase(Locale.ROOT).startsWith("text/html");
    }

    /**
     * Decides from the start of a response whether it is an HTML document. Leading white space and HTML comments
     * are skipped.
     *
     * @param start CharSequence the first characters written
     * @return Boolean TRUE for a document, FALSE for anything else, null when more characters are needed
     */
    static Boolean looksLikeDocument(CharSequence start) {
        int i = 0;
        int n = start.length();
        while (true) {
            while (i < n && Character.isWhitespace(start.charAt(i))) {
                i++;
            }
            if (i + 4 <= n && start.subSequence(i, i + 4).toString().equals("<!--")) {
                int close = indexOf(start, "-->", i + 4);
                if (close < 0) {
                    return n - i > MAX_HELD ? Boolean.FALSE : null;
                }
                i = close + 3;
                continue;
            }
            break;
        }
        if (i >= n) {
            return null;
        }
        if (start.charAt(i) != '<') {
            return Boolean.FALSE;
        }
        String rest = start.subSequence(i, Math.min(n, i + 10)).toString().toLowerCase(Locale.ROOT);
        if (rest.length() < 4 && rest.startsWith("<!")) {
            // could still become a comment or a doctype
            return null;
        }
        for (String opening : DOCUMENT_OPENINGS) {
            if (rest.startsWith(opening)) {
                return Boolean.TRUE;
            }
            if (opening.startsWith(rest)) {
                // too few characters to tell yet
                return null;
            }
        }
        return Boolean.FALSE;
    }

    private static int indexOf(CharSequence text, String what, int from) {
        return text.toString().indexOf(what, from);
    }

    /** How a document starts; fragments (a div, a table row) do not start like this. */
    private static final String[] DOCUMENT_OPENINGS = {"<!doctype", "<html", "<head"};

    /** Most characters held while looking for the end of the head; past this the page is sent unchanged. */
    private static final int MAX_HELD = 256 * 1024;

    /** Matches where the tag goes when there is no closing head tag. */
    private static final Pattern BODY_START = Pattern.compile("<body[\\s>]", Pattern.CASE_INSENSITIVE);

    /**
     * Writer that sends a response straight through, except that the start of an HTML document is held until the
     * end of its head is seen, so the script tag can be put there. Nothing else is held, so a forward or include,
     * after which the container finishes the response itself, loses nothing.
     */
    private static final class InjectingWriter extends java.io.Writer {
        private static final int DECIDING = 0;
        private static final int SCANNING = 1;
        private static final int PASSING = 2;

        private final java.io.Writer out;
        private final String scriptPath;
        private final StringBuilder held = new StringBuilder();
        private int state = DECIDING;

        InjectingWriter(java.io.Writer out, String scriptPath) {
            this.out = out;
            this.scriptPath = scriptPath;
        }

        @Override
        public void write(char[] cbuf, int off, int len) throws IOException {
            if (state == PASSING) {
                out.write(cbuf, off, len);
                return;
            }
            held.append(cbuf, off, len);
            advance();
        }

        @Override
        public void write(String str, int off, int len) throws IOException {
            if (state == PASSING) {
                out.write(str, off, len);
                return;
            }
            held.append(str, off, off + len);
            advance();
        }

        private void advance() throws IOException {
            if (state == DECIDING) {
                Boolean document = looksLikeDocument(held);
                if (document == null) {
                    return;
                }
                if (!document) {
                    release(held.toString());
                    return;
                }
                state = SCANNING;
            }
            String text = held.toString();
            if (HAS_SCRIPT.matcher(text).find()) {
                release(text);
                return;
            }
            Matcher at = HEAD_END.matcher(text);
            if (!at.find()) {
                at = BODY_START.matcher(text);
                if (!at.find()) {
                    if (text.length() > MAX_HELD) {
                        release(text);
                    }
                    return;
                }
            }
            String tag = "<script src=\"" + scriptPath + "\"></script>";
            release(text.substring(0, at.start()) + tag + text.substring(at.start()));
        }

        private void release(String text) throws IOException {
            held.setLength(0);
            state = PASSING;
            out.write(text);
        }

        /** Sends anything still held, unchanged. */
        void drain() throws IOException {
            if (state != PASSING && held.length() > 0) {
                release(held.toString());
            }
            state = PASSING;
        }

        /** Forgets what is held, as when the response buffer is reset. */
        void discard() {
            held.setLength(0);
            state = DECIDING;
        }

        @Override
        public void flush() throws IOException {
            // the held start of a document waits for the end of its head; everything else is flushed
            if (state == PASSING) {
                out.flush();
            }
        }

        @Override
        public void close() throws IOException {
            drain();
            out.close();
        }
    }

    /**
     * Response whose writer inserts the script into HTML documents. Output written as bytes, and responses that
     * are not HTML when the writer is first asked for, go straight through.
     */
    private static final class HoldingResponse extends HttpServletResponseWrapper {
        private final String scriptPath;
        private InjectingWriter injecting;
        private PrintWriter writer;

        HoldingResponse(HttpServletResponse response, String scriptPath) {
            super(response);
            this.scriptPath = scriptPath;
        }

        @Override
        public PrintWriter getWriter() throws IOException {
            if (writer != null) {
                return writer;
            }
            if (!isHtml(getContentType())) {
                return super.getWriter();
            }
            injecting = new InjectingWriter(super.getWriter(), scriptPath);
            writer = new PrintWriter(injecting);
            return writer;
        }

        @Override
        public void setContentLength(int len) {
            // the script tag changes the length of an HTML page; the container then sends it chunked
            if (!isHtml(getContentType())) {
                super.setContentLength(len);
            }
        }

        @Override
        public void setContentLengthLong(long len) {
            if (!isHtml(getContentType())) {
                super.setContentLengthLong(len);
            }
        }

        @Override
        public void flushBuffer() throws IOException {
            if (writer != null) {
                writer.flush();
            }
            super.flushBuffer();
        }

        @Override
        public void resetBuffer() {
            if (injecting != null) {
                injecting.discard();
            }
            super.resetBuffer();
        }

        @Override
        public void reset() {
            if (injecting != null) {
                injecting.discard();
            }
            super.reset();
        }

        @Override
        public void sendError(int sc) throws IOException {
            if (injecting != null) {
                injecting.discard();
            }
            super.sendError(sc);
        }

        @Override
        public void sendError(int sc, String msg) throws IOException {
            if (injecting != null) {
                injecting.discard();
            }
            super.sendError(sc, msg);
        }

        @Override
        public void sendRedirect(String location) throws IOException {
            if (injecting != null) {
                injecting.discard();
            }
            super.sendRedirect(location);
        }

        /**
         * Sends anything still held at the end of the request.
         *
         * @throws IOException if writing fails
         */
        void finish() throws IOException {
            if (injecting != null) {
                writer.flush();
                injecting.drain();
                writer.flush();
            }
        }
    }
}
