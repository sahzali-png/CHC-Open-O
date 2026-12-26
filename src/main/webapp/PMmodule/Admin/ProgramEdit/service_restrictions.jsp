<%@ page import="ca.openosp.openo.PMmodule.model.ProgramClientRestriction" %>
<%@ page import="ca.openosp.openo.commn.model.Provider" %>
<%@ page import="org.owasp.encoder.Encode" %>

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
    Service Restrictions tab of the program edit page (included by ProgramManagerForm.jsp): sets the maximum
    and default length of new service restrictions in this program, and lists the current and disabled
    service restrictions, each of which can be disabled or enabled again.

    Request attributes: service_restrictions and disabled_service_restrictions (List of
    ProgramClientRestriction).
    Action property: program (the program being edited, for the restriction lengths).

    @since 2005-10-01
--%>
<%@ include file="/taglibs.jsp" %>
<script>
    function saveRestrictionSettings() {
        var maxDays = document.getElementById('maximumServiceRestrictionDays').value.trim();
        if (maxDays !== '' && !/^[0-9]+$/.test(maxDays)) {
            alert("Maximum length of service restriction '" + maxDays + "' is not a number");
            return false;
        }
        var defDays = document.getElementById('defaultServiceRestrictionDays').value.trim();
        if (defDays === '' || !/^[0-9]+$/.test(defDays)) {
            alert("Default length of service restriction '" + defDays + "' is not a number");
            return false;
        }
        pmmSubmit('save_restriction_settings', {
            'program.maximumServiceRestrictionDays': maxDays,
            'program.defaultServiceRestrictionDays': defDays
        });
    }

    function disableRestriction(id) {
        pmmSubmit('disable_restriction', {'restriction.id': id});
    }

    function enableRestriction(id) {
        pmmSubmit('enable_restriction', {'restriction.id': id});
    }
</script>
<div class="tabs" id="tabs">
    <table cellpadding="3" cellspacing="0" border="0">
        <tr>
            <th title="Service Restrictions">Service Restriction Settings</th>
        </tr>
    </table>
</div>
Please define the following parameters control the behaviour of new service restrictions for this program.
<table width="100%" border="1" cellspacing="2" cellpadding="3">
    <tr class="b">
        <td width="20%">Maximum length of service restriction (in days):</td>
        <td><input type="text" id="maximumServiceRestrictionDays" size="4" maxlength="4"
                   value="<c:out value="${program.maximumServiceRestrictionDays}"/>"/>&nbsp;(empty or zero
            means no maximum)
        </td>
    </tr>
    <tr class="b">
        <td width="20%">Default service restriction length (in days):</td>
        <td><input type="text" id="defaultServiceRestrictionDays" size="4" maxlength="4"
                   value="<c:out value="${program.defaultServiceRestrictionDays}"/>"/></td>
    </tr>
    <tr>
        <td colspan="2">
            <input type="button" value="Save" onclick="return saveRestrictionSettings()"/>
        </td>
    </tr>
</table>
<br/>
<div class="tabs" id="tabs">
    <table cellpadding="3" cellspacing="0" border="0">
        <tr>
            <th title="Service Restrictions">Current Service Restrictions</th>
        </tr>
    </table>
</div>

<display:table class="simple" cellspacing="2" cellpadding="3" id="restriction" name="service_restrictions"
                  export="false" pagesize="0" requestURI="/PMmodule/ProgramManager.do">
    <display:setProperty name="paging.banner.placement" value="bottom"/>
    <display:setProperty name="basic.msg.empty_list"
                            value="No service restrictions currently in place for this program."/>

    <display:column sortable="false">
        <%
            String demographicNo = "" + ((ProgramClientRestriction) pageContext.getAttribute("restriction")).getDemographicNo();
        %>
        <caisirole:SecurityAccess accessName="Disable service restriction" accessType="access"
                                  providerNo='<%=((Provider) request.getSession().getAttribute("provider")).getProviderNo()%>'
                                  demoNo="<%=demographicNo%>" programId='<%=(String) request.getAttribute("id")%>'>
            <a onclick="disableRestriction('<c:out value="${restriction.id}"/>');return false;"
               href="javascript:void(0);"> Disable </a>
        </caisirole:SecurityAccess>
    </display:column>
    <display:column property="id" sortable="true" title="Id"/>
    <display:column property="client.formattedName" sortable="true" title="Client"/>
    <display:column property="provider.formattedName" sortable="true" title="Restricted By"/>
    <display:column property="comments" sortable="true" title="Comments"/>
    <display:column property="startDate" sortable="true" title="Start date"/>
    <display:column property="endDate" sortable="true" title="End date"/>
</display:table>

<br/>
<div class="tabs" id="tabs">
    <table cellpadding="3" cellspacing="0" border="0">
        <tr>
            <th title="Service Restrictions">Disabled Service Restrictions</th>
        </tr>
    </table>
</div>

<display:table class="simple" cellspacing="2" cellpadding="3" id="restriction" name="disabled_service_restrictions"
                  export="false" pagesize="0" requestURI="/PMmodule/ProgramManager.do">
    <display:setProperty name="paging.banner.placement" value="bottom"/>
    <display:setProperty name="basic.msg.empty_list"
                            value="No service restrictions currently in place for this program."/>

    <display:column sortable="false">
        <%
            String demographicNo = "" + ((ProgramClientRestriction) pageContext.getAttribute("restriction")).getDemographicNo();
        %>
        <caisirole:SecurityAccess accessName="Create service restriction" accessType="access"
                                  providerNo='<%=((Provider) request.getSession().getAttribute("provider")).getProviderNo()%>'
                                  demoNo="<%=demographicNo%>" programId='<%=(String) request.getAttribute("id")%>'>
            <a onclick="enableRestriction('<c:out value="${restriction.id}"/>');return false;"
               href="javascript:void(0);"> Enable </a>
        </caisirole:SecurityAccess>
    </display:column>
    <display:column property="id" sortable="true" title="Id"/>
    <display:column property="client.formattedName" sortable="true" title="Client"/>
    <display:column property="provider.formattedName" sortable="true" title="Restricted By"/>
    <display:column property="comments" sortable="true" title="Comments"/>
    <display:column property="startDate" sortable="true" title="Start date"/>
    <display:column property="endDate" sortable="true" title="End date"/>
</display:table>
