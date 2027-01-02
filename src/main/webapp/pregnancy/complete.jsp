<%--
    Copyright (c) 2027. OpenO EMR. All Rights Reserved.
    This software is published under the GPL GNU General Public License.
    This program is free software; you can redistribute it and/or
    modify it under the terms of the GNU General Public License
    as published by the Free Software Foundation; either version 2
    of the License, or (at your option) any later version.
    This program is distributed in the hope that it will be useful,
    but WITHOUT ANY WARRANTY; without even the implied warranty of
    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
    GNU General Public License for more details.
    You should have received a copy of the GNU General Public License
    along with this program; if not, write to the Free Software
    Foundation, Inc., 59 Temple Place - Suite 330, Boston, MA 02111-1307, USA.
--%>
<%--
    Completes or deletes a pregnancy episode (the current pregnancy under eChart's "Pregnancy" heading).

    Shown by Pregnancy.do?method=complete, and again by doComplete / doDelete: with "close" set after a change
    (refreshes the encounter and closes the window), or with "error" to show a problem. Both buttons POST, so
    the change carries the CSRF token.

    Request attributes: episode (Episode), error (String), close (Boolean).

    @since 2027-01-02
--%>
<!DOCTYPE html>
<%@ page contentType="text/html;charset=UTF-8" %>
<%@ page import="ca.openosp.openo.commn.model.Episode" %>
<%@ page import="org.owasp.encoder.Encode" %>
<%
    if (session.getAttribute("userrole") == null) {
        response.sendRedirect(request.getContextPath() + "/logout.jsp");
        return;
    }
    String ctx = request.getContextPath();
    Episode episode = (Episode) request.getAttribute("episode");
    String error = (String) request.getAttribute("error");
    boolean close = Boolean.TRUE.equals(request.getAttribute("close"));
    String endDate = request.getParameter("endDate");
    String notes = request.getParameter("notes");
    if (notes == null && episode != null && episode.getNotes() != null) {
        notes = episode.getNotes();
    }
%>
<html>
<head>
    <meta charset="UTF-8">
    <title>Complete pregnancy</title>
    <link href="<%=ctx%>/css/bootstrap.css" rel="stylesheet" type="text/css">
    <style>body { padding: 1em; } textarea { width: 95%; }</style>
    <script>
        function refreshEncounter() {
            try {
                if (window.opener && window.opener.reloadNav) {
                    window.opener.reloadNav('pregnancy');
                }
            } catch (e) {
                // the encounter window was closed or navigated away
            }
        }
    </script>
</head>
<body>
<% if (close) { %>
<script>refreshEncounter(); window.close();</script>
<p>Saved. You can close this window.</p>
<% } else { %>
<h3>Complete pregnancy</h3>
<% if (error != null) { %>
<div class="alert alert-error"><%=Encode.forHtml(error)%></div>
<% } %>
<% if (episode != null) { %>
<p><strong><%=Encode.forHtml(String.valueOf(episode.getDescription()))%></strong>, started
    <%=Encode.forHtml(episode.getStartDateStr())%> (<%=Encode.forHtml(String.valueOf(episode.getStatus()))%>)</p>
<% if ("Current".equals(episode.getStatus())) { %>
<form method="post" action="<%=ctx%>/Pregnancy.do">
    <input type="hidden" name="episodeId" value="<%=Encode.forHtmlAttribute(String.valueOf(episode.getId()))%>">
    <label for="endDate">End date</label>
    <input type="date" id="endDate" name="endDate" placeholder="YYYY-MM-DD"
           value="<%=Encode.forHtmlAttribute(endDate == null ? "" : endDate)%>">
    <label for="notes">Notes</label>
    <textarea id="notes" name="notes" rows="5"><%=Encode.forHtml(notes == null ? "" : notes)%></textarea>
    <div>
        <button type="submit" class="btn btn-primary" name="method" value="doComplete">Complete</button>
        <button type="submit" class="btn btn-danger" name="method" value="doDelete"
                onclick="return confirm('Delete this pregnancy? Use this only for one recorded in error.');">Delete
        </button>
        <button type="button" class="btn" onclick="window.close()">Cancel</button>
    </div>
</form>
<% } else { %>
<button type="button" class="btn" onclick="window.close()">Close</button>
<% } %>
<% } %>
<% } %>
</body>
</html>
