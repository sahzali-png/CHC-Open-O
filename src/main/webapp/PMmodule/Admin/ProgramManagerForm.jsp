<%--


    Copyright (c) 2005-2012. Centre for Research on Inner City Health, St. Michael's Hospital, Toronto. All Rights Reserved.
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

    This software was written for
    Centre for Research on Inner City Health, St. Michael's Hospital,
    Toronto, Ontario, Canada

--%>
<%--
    Program edit page for the PMmodule program manager (PMmodule/ProgramManager.do, result "edit").

    Draws the tab bar and includes the selected tab from /PMmodule/Admin/ProgramEdit/. Every tab is part of
    the one form "programManagerForm"; its hidden fields carry the program id (bound to program.id for the
    action's save and delete methods), the method to call, and the selected tab (view.tab, view.subtab).

    The tab to include comes from the view.tab / view.subtab request parameters (or the view.tab request
    attribute the action sets), and only the pages in the allowlist below can be included.

    Request attributes: id (String program id, absent for a new program), programName, and the lists each
    tab reads (see ProgramManager2Action.setEditAttributes).

    @since 2005-10-01
--%>
<%@ include file="/taglibs.jsp" %>
<%@ page import="java.util.Arrays" %>
<%@ page import="java.util.LinkedHashMap" %>
<%@ page import="java.util.HashSet" %>
<%@ page import="java.util.Map" %>
<%@ page import="java.util.Set" %>
<%@ page import="org.apache.commons.lang3.StringUtils" %>
<%@ page import="org.owasp.encoder.Encode" %>
<%@ include file="/PMmodule/Admin/pmmHeader.jspf" %>
<%
    // Tabs in display order, with the security object that lets a user see each one.
    Map<String, String> tabObjects = new LinkedHashMap<String, String>();
    tabObjects.put("General", "_pmm_editProgram.general");
    tabObjects.put("Staff", "_pmm_editProgram.staff");
    tabObjects.put("Function User", "_pmm_editProgram.functionUser");
    tabObjects.put("Teams", "_pmm_editProgram.teams");
    tabObjects.put("Clients", "_pmm_editProgram.clients");
    tabObjects.put("Queue", "_pmm_editProgram.queue");
    tabObjects.put("Access", "_pmm_editProgram.access");
    tabObjects.put("Client Status", "_pmm_editProgram.clientStatus");
    tabObjects.put("Service Restrictions", "_pmm_editProgram.serviceRestrictions");
    tabObjects.put("Vacancies", "_pmm_editProgram.vacancies");

    // The only pages under /PMmodule/Admin/ProgramEdit/ that a tab or subtab name can select.
    Set<String> tabPages = new HashSet<String>(Arrays.asList("general", "staff", "function_user", "teams",
            "clients", "queue", "access", "client_status", "service_restrictions", "vacancies", "vacancy_add",
            "vacancy_templates", "vacancy_template_add"));

    String programId = (String) request.getAttribute("id");
    boolean existingProgram = StringUtils.isNotBlank(programId) && !"null".equals(programId);

    String selectedTab = request.getParameter("view.tab");
    if (StringUtils.isBlank(selectedTab)) {
        selectedTab = (String) request.getAttribute("view.tab");
    }
    String selectedSubtab = request.getParameter("view.subtab");
    selectedTab = StringUtils.trimToEmpty(selectedTab);
    selectedSubtab = StringUtils.trimToEmpty(selectedSubtab);

    // A subtab that differs from its tab (for example Vacancy Templates under General) selects the page.
    String pageName = selectedTab;
    if (!selectedSubtab.isEmpty() && !selectedSubtab.equalsIgnoreCase(selectedTab)) {
        pageName = selectedSubtab;
    }
    String pageKey = pageName.toLowerCase().replaceAll(" ", "_");
    if (!existingProgram || !tabPages.contains(pageKey)) {
        pageKey = "general";
    }
    request.setAttribute("pmmTabPage", "/PMmodule/Admin/ProgramEdit/" + pageKey + ".jsp");

    // The highlighted tab: the selected tab if it is a known one, otherwise General.
    String activeTab = "General";
    for (String tab : tabObjects.keySet()) {
        if (tab.equalsIgnoreCase(selectedTab)) {
            activeTab = tab;
        }
    }
    if ("vacancy_add".equals(pageKey)) {
        activeTab = "Vacancies";
    }

    String roleName$ = session.getAttribute("userrole") + "," + session.getAttribute("user");
%>
<script type="text/javascript">
    var pmmEditUrl = '<%=Encode.forJavaScript(request.getContextPath() + "/PMmodule/ProgramManager.do?method=edit&id=" + (existingProgram ? programId : ""))%>';

    // Opens a tab (and optionally a subtab and a vacancy or template id) with a plain GET, so that
    // switching tabs never submits the fields of the current tab.
    function clickLink(tabName, subtabName, id) {
        var url = pmmEditUrl + '&view.tab=' + encodeURIComponent(tabName);
        if (subtabName) {
            url += '&view.subtab=' + encodeURIComponent(subtabName);
        }
        if (id !== undefined && id !== null && id !== '') {
            url += '&vacancyOrTemplateId=' + encodeURIComponent(id);
        }
        window.location.href = url;
    }

    function clickTab2(tabName, subtabName) {
        clickLink(tabName, subtabName, '');
    }

    function clickTab(name) {
        clickLink(name, name, '');
    }

    // Submits the form to the given action method, first setting (or adding) the named hidden fields.
    function pmmSubmit(method, fields) {
        var form = document.forms['programManagerForm'];
        form.elements['method'].value = method;
        if (fields) {
            for (var name in fields) {
                if (!Object.prototype.hasOwnProperty.call(fields, name)) {
                    continue;
                }
                var field = form.elements[name];
                if (!field) {
                    field = document.createElement('input');
                    field.type = 'hidden';
                    field.name = name;
                    form.appendChild(field);
                }
                field.value = fields[name];
            }
        }
        form.submit();
    }
</script>

<% if (existingProgram) { %>
<table width="100%">
    <tr>
        <td style="text-align: right;"><c:out value="${programName}"/></td>
    </tr>
</table>
<div class="tabs">
    <table cellpadding="0" cellspacing="0" border="0">
        <tr>
            <%
                for (Map.Entry<String, String> tab : tabObjects.entrySet()) {
                    String tabName = tab.getKey();
                    boolean active = tabName.equals(activeTab);
            %>
            <security:oscarSec roleName="<%=roleName$%>" objectName="<%=tab.getValue()%>" rights="r">
                <td<%= active ? " style=\"background-color: #555;\"" : "" %>><a href="javascript:void(0)"
                        onclick="clickTab('<%=Encode.forJavaScriptAttribute(tabName)%>');return false;"><%=Encode.forHtml(tabName)%></a></td>
            </security:oscarSec>
            <% } %>
        </tr>
    </table>
</div>
<% } %>

<form name="programManagerForm" id="programManagerForm"
      action="${pageContext.request.contextPath}/PMmodule/ProgramManager.do" method="post">
    <input type="hidden" name="method" value="edit"/>
    <input type="hidden" name="id" value="<c:out value="${id}"/>"/>
    <% if (existingProgram) { %>
    <input type="hidden" name="program.id" value="<c:out value="${id}"/>"/>
    <% if (!"general".equals(pageKey)) { %>
    <input type="hidden" name="program.name" value="<c:out value="${programName}"/>"/>
    <% } %>
    <% } %>
    <input type="hidden" name="view.tab" value="<%=Encode.forHtmlAttribute(selectedTab)%>"/>
    <input type="hidden" name="view.subtab" value="<%=Encode.forHtmlAttribute(selectedSubtab)%>"/>
    <input type="hidden" name="vacancyOrTemplateId" value="<c:out value="${vacancyOrTemplateId}"/>"/>

    <% if (existingProgram) { %>
    <security:oscarSec roleName="<%=roleName$%>" objectName="<%=tabObjects.get(activeTab)%>" rights="r">
        <jsp:include page="${pmmTabPage}"/>
    </security:oscarSec>
    <% } else { %>
    <jsp:include page="/PMmodule/Admin/ProgramEdit/general.jsp"/>
    <% } %>
</form>
<%@ include file="/PMmodule/Admin/pmmFooter.jspf" %>
