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
    Teams tab of the program edit page (included by ProgramManagerForm.jsp): lists the program's teams with
    their staff and clients, and adds or deletes a team.

    Request attributes: teams (List of ProgramTeam with providers and admissions filled in).

    @since 2005-10-01
--%>
<%@ include file="/taglibs.jsp" %>
<script>
    function deleteTeam(id) {
        if (!confirm("Are you sure you want to delete the team entry?")) {
            return;
        }
        pmmSubmit('delete_team', {'team.id': id});
    }

    function add_team() {
        var name = document.getElementById('newTeamName').value.trim();
        if (name === '') {
            alert('You must choose a team name');
            return false;
        }
        pmmSubmit('save_team', {'team.name': name});
    }
</script>
<div class="tabs">
    <table cellpadding="3" cellspacing="0" border="0">
        <tr>
            <th title="Programs">Team Management</th>
        </tr>
    </table>
</div>
<!-- show current staff -->
<display:table class="simple" cellspacing="2" cellpadding="3" id="team" name="teams" export="false" pagesize="0"
               requestURI="/PMmodule/ProgramManager.do">
    <display:setProperty name="paging.banner.placement" value="bottom"/>
    <display:setProperty name="basic.msg.empty_list" value="No teams are currently defined for this program."/>
    <display:column sortable="false" title="">
        <a onclick="deleteTeam('<c:out value="${team.id}"/>');return false;" href="javascript:void(0);"> Delete </a>
    </display:column>
    <display:column property="name" sortable="true" title="Name"/>
    <display:column sortable="true" title="Staff">
        <ul>
            <c:forEach var="provider" items="${team.providers}">
                <li><c:out value="${provider.provider.formattedName}"/> (<c:out value="${provider.role.name}"/>)</li>
            </c:forEach>
        </ul>
    </display:column>
    <display:column sortable="true" title="Clients">
        <ul>
            <c:forEach var="admission" items="${team.admissions}">
                <li><c:out value="${admission.client.formattedName}"/></li>
            </c:forEach>
        </ul>
    </display:column>
</display:table>
<br/>
<table width="100%" border="1" cellspacing="2" cellpadding="3">
    <tr class="b">
        <td width="20%">Name:</td>
        <td><input type="text" id="newTeamName" size="50" maxlength="255"/></td>
    </tr>
    <tr>
        <td colspan="2"><input type="button" value="Save" onclick="add_team()"/>
            <button type="button" onclick="window.history.back();">Cancel</button>
        </td>
    </tr>
</table>
