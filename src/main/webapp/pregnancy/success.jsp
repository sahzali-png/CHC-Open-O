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
    Result of starting a pregnancy (eChart "Pregnancy" + menu: Normal, High Risk, Multiple, Ectopic).

    Shown by Pregnancy.do?method=create, in three cases:
      - GET: asks the user to confirm (attribute "confirm"); the Start button POSTs the same request, so the
        episode is only created by a form carrying the CSRF token.
      - an error (attribute "error"), for example a pregnancy already in progress.
      - created: refreshes the encounter's Pregnancy heading and opens the new ON AR Enhanced record
        (attributes "demographicNo" and "formId").

    Request attributes: confirm, description, code, codetype, demographicNo, formId, error.

    @since 2027-01-02
--%>
<!DOCTYPE html>
<%@ page contentType="text/html;charset=UTF-8" %>
<%@ page import="org.owasp.encoder.Encode" %>
<%
    if (session.getAttribute("userrole") == null) {
        response.sendRedirect(request.getContextPath() + "/logout.jsp");
        return;
    }
    String ctx = request.getContextPath();
    String error = (String) request.getAttribute("error");
    boolean confirm = Boolean.TRUE.equals(request.getAttribute("confirm"));
    String demographicNo = String.valueOf(request.getAttribute("demographicNo"));
    Object formId = request.getAttribute("formId");
%>
<html>
<head>
    <meta charset="UTF-8">
    <title>Start pregnancy</title>
    <link href="<%=ctx%>/css/bootstrap.css" rel="stylesheet" type="text/css">
    <style>body { padding: 1em; }</style>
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
<% if (error != null) { %>
<div class="alert alert-error"><%=Encode.forHtml(error)%></div>
<button type="button" class="btn" onclick="refreshEncounter(); window.close()">Close</button>
<% } else if (confirm) { %>
<h3>Start a pregnancy</h3>
<p>Start a <strong><%=Encode.forHtml(String.valueOf(request.getAttribute("description")))%></strong> pregnancy for this
    patient? A new ON AR Enhanced antenatal record is opened for it.</p>
<form method="post" action="<%=ctx%>/Pregnancy.do">
    <input type="hidden" name="method" value="create">
    <input type="hidden" name="demographicNo" value="<%=Encode.forHtmlAttribute(demographicNo)%>">
    <input type="hidden" name="code" value="<%=Encode.forHtmlAttribute(String.valueOf(request.getAttribute("code")))%>">
    <input type="hidden" name="codetype" value="<%=Encode.forHtmlAttribute(String.valueOf(request.getAttribute("codetype")))%>">
    <button type="submit" class="btn btn-primary">Start</button>
    <button type="button" class="btn" onclick="window.close()">Cancel</button>
</form>
<% } else { %>
<p>Pregnancy started. Opening the antenatal record&hellip;</p>
<script>
    refreshEncounter();
    window.location.replace('<%=Encode.forJavaScript(ctx + "/form/formonarenhanced.jsp?demographic_no=" + Encode.forUriComponent(demographicNo) + "&formId=" + Encode.forUriComponent(String.valueOf(formId)))%>');
</script>
<% } %>
</body>
</html>
