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
    Queue tab of the program edit page (included by ProgramManagerForm.jsp): lists the clients referred to
    the program and waiting for admission (and, with integrated referrals, the remote queue), and removes a
    client from the queue.

    Request attributes: queue (List of ProgramQueue), remoteQueue (List of RemoteQueueEntry, optional).

    @since 2005-10-01
--%>
<%@ include file="/taglibs.jsp" %>
<script type="text/javascript">
    function removeFromQueue(id) {
        pmmSubmit('remove_queue', {'queue.id': id});
    }

    function removeFromRemoteQueue(remoteReferralId) {
        pmmSubmit('remove_remote_queue', {'remoteReferralId': remoteReferralId});
    }
</script>
<div class="tabs" id="tabs">
    <table cellpadding="3" cellspacing="0" border="0">
        <tr>
            <th title="Programs">Local Queue</th>
        </tr>
    </table>
</div>
<!-- show current clients -->
<display:table class="simple" cellspacing="2" cellpadding="3" id="queue_entry" name="queue" export="false" pagesize="0"
               requestURI="/PMmodule/ProgramManager.do">
    <display:setProperty name="paging.banner.placement" value="bottom"/>
    <display:setProperty name="basic.msg.empty_list" value="Queue is empty."/>
    <display:column sortable="false" title="">
        <a href="javascript:void(0);" onclick="removeFromQueue('<c:out value="${queue_entry.id}"/>');return false;">
            Remove </a>
    </display:column>
    <display:column property="clientFormattedName" sortable="true" title="Client Name"/>
    <display:column property="referralDate" sortable="true" title="Referral Date"/>
    <display:column property="providerFormattedName" sortable="true" title="Referring Provider"/>
    <caisi:isModuleLoad moduleName="pmm.refer.temporaryAdmission.enabled">
        <display:column property="temporaryAdmission" sortable="true" title="Temporary Admission"/>
    </caisi:isModuleLoad>
    <display:column property="notes" sortable="true" title="Notes"/>
</display:table>

<c:if test="${remoteQueue!=null}">
    <br/><br/>


    <div class="tabs" id="tabs">
        <table cellpadding="3" cellspacing="0" border="0">
            <tr>
                <th title="Programs">Remote Queue</th>
            </tr>
        </table>
    </div>
    <!-- show current clients -->
    <display:table class="simple" cellspacing="2" cellpadding="3" id="queue_entry" name="remoteQueue" export="false"
                   pagesize="0" requestURI="/PMmodule/ProgramManager.do">
        <display:setProperty name="paging.banner.placement" value="bottom"/>
        <display:setProperty name="basic.msg.empty_list" value="Queue is empty."/>
        <display:column sortable="false" title="">
            <a href="javascript:void(0);" onclick="removeFromRemoteQueue('<c:out
                    value="${queue_entry.referral.referralId}"/>');return false;"> Remove </a>
        </display:column>
        <display:column property="clientName" sortable="true" title="Client Name"/>
        <display:column property="referral.referralDate" sortable="true" title="Referral Date"/>
        <display:column property="providerName" sortable="true" title="Referring Provider"/>
        <display:column property="referral.reasonForReferral" sortable="true" title="Notes"/>
    </display:table>
</c:if>
