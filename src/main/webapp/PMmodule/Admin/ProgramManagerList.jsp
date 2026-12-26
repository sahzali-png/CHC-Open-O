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
    Program list for the PMmodule program manager (PMmodule/ProgramManager.do, result "list").

    Shows a search form (status, type, facility) and the programs the action put in the "programs"
    request attribute, with links to edit, view and delete each program.

    Request attributes: programs (List of Program), facilities (List of Facility).
    Action properties: searchStatus, searchType, searchFacilityId (the last search, re-selected).

    @since 2005-10-01
--%>
<%@ include file="/taglibs.jsp" %>
<%@ include file="/PMmodule/Admin/pmmHeader.jspf" %>
<script>
    function ConfirmDelete(name) {
        return confirm("Are you sure you want to delete " + name + " ?");
    }
</script>
<div class="tabs" id="tabs">
    <table cellpadding="3" cellspacing="0" border="0">
        <tr>
            <th title="Programs">Programs</th>
        </tr>
    </table>
</div>
<form name="programManagerForm" id="programManagerForm" action="${pageContext.request.contextPath}/PMmodule/ProgramManager.do" method="post">
    <input type="hidden" name="method" value="list"/>
    <table class="simple" cellspacing="2" cellpadding="3" width="100%">
        <thead>
        <tr>
            <th>Status</th>
            <th>Type</th>
            <th>Facility</th>
            <th>&nbsp;</th>
        </tr>
        </thead>
        <tbody>
        <tr>
            <td><select name="searchStatus" id="searchStatus">
                <option value="Any" <c:if test="${searchStatus == 'Any'}">selected</c:if>>Any</option>
                <option value="active" <c:if test="${searchStatus == 'active'}">selected</c:if>>active</option>
                <option value="inactive" <c:if test="${searchStatus == 'inactive'}">selected</c:if>>inactive</option>
            </select></td>
            <td><select name="searchType" id="searchType">
                <option value="Any" <c:if test="${searchType == 'Any'}">selected</c:if>>Any</option>
                <option value="Service" <c:if test="${searchType == 'Service'}">selected</c:if>>Service</option>
                <caisi:isModuleLoad moduleName="TORONTO_RFQ" reverse="false">
                    <option value="External" <c:if test="${searchType == 'External'}">selected</c:if>>External</option>
                    <option value="community" <c:if test="${searchType == 'community'}">selected</c:if>>Community</option>
                </caisi:isModuleLoad>
            </select></td>
            <td><select name="searchFacilityId" id="searchFacilityId">
                <option value="0">Any</option>
                <c:forEach var="facility" items="${facilities}">
                    <option value="<c:out value="${facility.id}"/>" <c:if test="${searchFacilityId == facility.id}">selected</c:if>>
                        <c:out value="${facility.name}"/>
                    </option>
                </c:forEach>
            </select></td>
            <td><input type="submit" name="search" value="Search"/></td>
        </tr>
        <tr>
            <td colspan="4">&nbsp;</td>
        </tr>
        </tbody>
    </table>
</form>
<display:table class="simple" cellspacing="2" cellpadding="3"
               id="program" name="programs" export="false" pagesize="0"
               requestURI="/PMmodule/ProgramManager.do">
    <display:setProperty name="paging.banner.placement" value="bottom"/>
    <display:setProperty name="paging.banner.item_name" value="program"/>
    <display:setProperty name="paging.banner.items_name" value="programs"/>
    <display:setProperty name="basic.msg.empty_list"
                         value="No programs found."/>

    <display:column sortable="false" title="">
        <c:url var="deleteUrl" value="/PMmodule/ProgramManager.do">
            <c:param name="method" value="delete"/>
            <c:param name="id" value="${program.id}"/>
            <c:param name="name" value="${program.name}"/>
        </c:url>
        <a onclick="return ConfirmDelete('${fn:escapeXml(program.nameJs)}')" href="<c:out value="${deleteUrl}"/>">
            Delete </a>
    </display:column>

    <c:choose>
        <c:when test="${program.programStatus=='active'}">
            <display:column sortable="false" title="">
                <a
                        href="<%=request.getContextPath() %>/PMmodule/ProgramManager.do?method=edit&id=<c:out value="${program.id}" />">
                    Edit </a>
            </display:column>
        </c:when>
        <c:otherwise>
            <display:column sortable="false" title="">
                Edit
            </display:column>
        </c:otherwise>
    </c:choose>

    <display:column sortable="true" title="Name">
        <a
                href="<%=request.getContextPath() %>/PMmodule/ProgramManagerView.do?id=<c:out value="${program.id}" />">
            <c:out value="${program.name}"/> </a>
    </display:column>
    <display:column property="description" sortable="true"
                    title="Description"/>
    <display:column property="type" sortable="true" title="Type"/>
    <display:column property="programStatus" sortable="true" title="Status"/>
    <display:column property="location" sortable="true" title="Location"/>
    <display:column sortable="true" title="Participation">
        <c:out value="${program.numOfMembers}"/>/<c:out
            value="${program.maxAllowed}"/>&nbsp;(<c:out
            value="${program.queueSize}"/> waiting)
    </display:column>
</display:table>
<%@ include file="/PMmodule/Admin/pmmFooter.jspf" %>
