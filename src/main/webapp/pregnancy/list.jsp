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
    Pregnancy episode list (eChart "Pregnancy" heading).

    Shown by Pregnancy.do?method=list. Lists the patient's current and completed pregnancy episodes;
    a current one links to the page that completes or deletes it.

    Request attributes (set by Pregnancy2Action, which checks the user may open the patient):
      episodes      List<Episode> current episodes first, then completed ones
      demographicNo Integer       the patient

    @since 2027-01-02
--%>
<!DOCTYPE html>
<%@ page contentType="text/html;charset=UTF-8" %>
<%@ page import="java.util.List" %>
<%@ page import="ca.openosp.openo.commn.model.Episode" %>
<%@ page import="org.owasp.encoder.Encode" %>
<%
    if (session.getAttribute("userrole") == null) {
        response.sendRedirect(request.getContextPath() + "/logout.jsp");
        return;
    }
    @SuppressWarnings("unchecked")
    List<Episode> episodes = (List<Episode>) request.getAttribute("episodes");
    String ctx = request.getContextPath();
%>
<html>
<head>
    <meta charset="UTF-8">
    <title>Pregnancies</title>
    <link href="<%=ctx%>/css/bootstrap.css" rel="stylesheet" type="text/css">
    <style>
        body { padding: 1em; }
        td.notes { white-space: pre-wrap; }
    </style>
</head>
<body>
<h3>Pregnancies</h3>
<% if (episodes == null || episodes.isEmpty()) { %>
<p>No pregnancies are recorded for this patient. Use the <strong>+</strong> next to <em>Pregnancy</em> in the
    encounter to start one.</p>
<% } else { %>
<table class="table table-striped table-condensed">
    <thead>
    <tr>
        <th>Type</th>
        <th>Start date</th>
        <th>End date</th>
        <th>Status</th>
        <th>Notes</th>
        <th></th>
    </tr>
    </thead>
    <tbody>
    <% for (Episode episode : episodes) { %>
    <tr>
        <td><%=Encode.forHtml(String.valueOf(episode.getDescription()))%></td>
        <td><%=Encode.forHtml(episode.getStartDateStr())%></td>
        <td><%=Encode.forHtml(episode.getEndDateStr())%></td>
        <td><%=Encode.forHtml(String.valueOf(episode.getStatus()))%></td>
        <td class="notes"><%=Encode.forHtml(episode.getNotes() == null ? "" : episode.getNotes())%></td>
        <td>
            <% if ("Current".equals(episode.getStatus())) { %>
            <a href="<%=ctx%>/Pregnancy.do?method=complete&amp;episodeId=<%=Encode.forUriComponent(String.valueOf(episode.getId()))%>">Complete or delete</a>
            <% } %>
        </td>
    </tr>
    <% } %>
    </tbody>
</table>
<% } %>
<button type="button" class="btn" onclick="window.close()">Close</button>
</body>
</html>
