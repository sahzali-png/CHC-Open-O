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
    Staff tab of the program edit page (included by ProgramManagerForm.jsp): lists the providers assigned to
    the program with their teams and roles, assigns or removes a team or role, and adds or deletes a provider.

    Request attributes: providers (List of ProgramProvider), teams (List of ProgramTeam), roles (List of
    Secrole), activeProviders (List of Provider).

    @since 2005-10-01
--%>
<%@ include file="/taglibs.jsp" %>
<style>
    .b th {
        color: black;
    }
</style>
<script>
    function deleteProvider(id) {
        if (!confirm("Are you sure you want to delete the staff entry?")) {
            return;
        }
        pmmSubmit('delete_provider', {'provider.id': id});
    }

    function assignTeam(id, selectBox) {
        var team_id = selectBox.options[selectBox.selectedIndex].value;
        if (team_id === '') {
            return;
        }
        pmmSubmit('assign_team', {'teamId': team_id, 'provider.id': id});
    }

    function removeTeam(id, team_id) {
        if (!confirm("Are you sure you want to delete the team entry?")) {
            return;
        }
        pmmSubmit('remove_team', {'teamId': team_id, 'provider.id': id});
    }

    function assignRole(id, selectBox) {
        var role_id = selectBox.options[selectBox.selectedIndex].value;
        pmmSubmit('assign_role', {'provider.roleId': role_id, 'provider.id': id});
    }

    function add_provider() {
        var providerNo = document.getElementById('newStaffProviderNo').value;
        if (providerNo === '') {
            alert('You must choose a provider');
            return false;
        }
        pmmSubmit('save_provider', {
            'provider.providerNo': providerNo,
            'provider.roleId': document.getElementById('newStaffRoleId').value
        });
    }
</script>
<div class="tabs">
    <table cellpadding="3" cellspacing="0" border="0">
        <tr>
            <th title="Programs">Staff</th>
        </tr>
    </table>
</div>
<!-- show current staff -->
<display:table class="simple" cellspacing="2" cellpadding="3" id="provider" name="providers" export="false" pagesize="0"
               requestURI="/PMmodule/ProgramManager.do">
    <display:setProperty name="paging.banner.placement" value="bottom"/>
    <display:setProperty name="basic.msg.empty_list" value="No staff currently assigned to this program."/>
    <display:column sortable="false" title="">
        <a href="javascript:void(0);" onclick="deleteProvider('<c:out value="${provider.id}"/>');return false;">
            Delete </a>
    </display:column>
    <display:column property="provider.formattedName" sortable="true" title="Name"/>
    <display:column property="provider.phone" sortable="true" title="Phone"/>
    <display:column sortable="false" title="Team">
        <table width="100%" cellspacing="2" cellpadding="2">
            <c:forEach var="team" items="${provider.teams}">
                <tr>
                    <td><c:out value="${team.name }"/></td>
                    <td><a href="javascript:void(0);" onclick="removeTeam('<c:out value="${provider.id}"/>','<c:out
                            value="${team.id}"/>');return false;">Remove</a>
                </tr>
            </c:forEach>
        </table>
        <select onchange="assignTeam('<c:out value="${provider.id}"/>',this)">
            <option value="" SELECTED></option>
            <c:forEach var="team" items="${teams}">
                <option value="<c:out value="${team.id}"/>"><c:out value="${team.name}"/></option>
            </c:forEach>
        </select>
    </display:column>
    <display:column sortable="false" title="Role">
        <select onchange="assignRole('<c:out value="${provider.id}"/>',this);">
            <option value="0">&nbsp;</option>
            <c:forEach var="role" items="${roles}">
                <c:choose>
                    <c:when test="${role.id == provider.roleId}">
                        <option value="<c:out value="${role.id}"/>" selected><c:out value="${role.name}"/></option>
                    </c:when>
                    <c:otherwise>
                        <option value="<c:out value="${role.id}"/>"><c:out value="${role.name}"/></option>
                    </c:otherwise>
                </c:choose>
            </c:forEach>
        </select>
    </display:column>
</display:table>
<br/>
<table width="100%" border="1" cellspacing="2" cellpadding="3">
    <tr class="b">
        <td width="20%">Provider:</td>
        <td>
            <select id="newStaffProviderNo">
                <option value="">&nbsp;</option>
                <c:forEach var="activeProvider" items="${activeProviders}">
                    <option value="<c:out value="${activeProvider.providerNo}"/>"><c:out value="${activeProvider.formattedName}"/></option>
                </c:forEach>
            </select>
        </td>
    </tr>
    <tr class="b">
        <td width="20%">Role:</td>
        <td>
            <select id="newStaffRoleId">
                <c:forEach var="role" items="${roles}">
                    <option value="<c:out value="${role.id}"/>"><c:out value="${role.name}"/></option>
                </c:forEach>
            </select>
        </td>
    </tr>
    <tr>
        <td colspan="2">
            <input type="button" value="Save" onclick="add_provider()"/>
            <button type="button" onclick="window.history.back();">Cancel</button>
        </td>
    </tr>
</table>
