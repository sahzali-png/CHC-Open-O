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
<%@ include file="/taglibs.jsp" %>
<%@ page import="ca.openosp.openo.PMmodule.model.ProgramSignature" %>
<%@ page import="ca.openosp.openo.PMmodule.model.Program" %>
<%@ page import="org.owasp.encoder.Encode" %>
<script>
    function isWholeNumber(value) {
        return /^[0-9]+$/.test(value);
    }

    function save() {
        var form = document.programManagerForm;
        var maxAllowed = form.elements['program.maxAllowed'].value.trim();
        if (!isWholeNumber(maxAllowed) || parseInt(maxAllowed, 10) <= 0) {
            alert('Maximum participants must be a positive integer');
            return false;
        }
        var ageFields = ['program.ageMin', 'program.ageMax'];
        for (var i = 0; i < ageFields.length; i++) {
            var age = form.elements[ageFields[i]].value.trim();
            if (age !== '' && !isWholeNumber(age)) {
                alert('Ages must be whole numbers');
                return false;
            }
        }
        if (form.elements['program.name'].value.trim().length <= 0) {
            alert('The program name can not be blank.');
            return false;
        }

        form.method.value = 'save';
        form.submit();
    }

    function getProgramSignatures(id) {
        if (id == null || id == "") return;
        var url = '<%=request.getContextPath() %>/PMmodule/ProgramManager.do?method=programSignatures&programId=';
        window.open(url + id, 'signature', 'width=600,height=600,scrollbars=1');
    }
</script>
<%
    Program p = (Program) request.getAttribute("oldProgram");

%>
<input type="hidden" name="old_maxAllowed"
       value=<%if(p!=null) { %> "<%=Encode.forHtml(String.valueOf(p.getMaxAllowed()))%>" <%} else { %> "0" <%} %> />
<input type="hidden" name="old_name" value=<%if(p!=null) { %> "<%=Encode.forHtmlAttribute(String.valueOf(p.getName()))%>" <%} else { %> "" <%} %> />
<input type="hidden" name="old_descr" value=<%if(p!=null) { %> "<%=Encode.forHtmlAttribute(String.valueOf(p.getDescription()))%>" <%} else { %> "" <%} %> />
<input type="hidden" name="old_type" value=<%if(p!=null) { %> "<%=Encode.forHtmlAttribute(String.valueOf(p.getType()))%>" <%} else { %> "" <%} %> />
<input type="hidden" name="old_address" value=<%if(p!=null) { %> "<%=Encode.forHtmlAttribute(String.valueOf(p.getAddress()))%>"<%} else { %> "" <%} %> />
<input type="hidden" name="old_phone" value=<%if(p!=null) { %> "<%=Encode.forHtmlAttribute(String.valueOf(p.getPhone()))%>" <%} else { %> "" <%} %> />
<input type="hidden" name="old_fax" value=<%if(p!=null) { %> "<%=Encode.forHtmlAttribute(String.valueOf(p.getFax()))%>" <%} else { %> "" <%} %> />
<input type="hidden" name="old_url" value=<%if(p!=null) { %> "<%=Encode.forHtmlAttribute(String.valueOf(p.getUrl()))%>" <%} else { %> "" <%} %> />
<input type="hidden" name="old_email" value=<%if(p!=null) { %> "<%=Encode.forHtmlAttribute(String.valueOf(p.getEmail()))%>" <%} else { %> "" <%} %> />
<input type="hidden" name="old_emergencyNumber"
       value=<%if(p!=null) { %> "<%=Encode.forHtml(String.valueOf(p.getEmergencyNumber()))%>"<%} else { %> "" <%} %> />
<input type="hidden" name="old_location" value=<%if(p!=null) { %> "<%=Encode.forHtmlAttribute(String.valueOf(p.getLocation()))%>" <%} else { %> "" <%} %> />
<input type="hidden" name="old_programStatus"
       value=<%if(p!=null) { %> "<%=Encode.forHtml(String.valueOf(p.getProgramStatus()))%>" <%} else { %> "" <%} %> />
<input type="hidden" name="old_manOrWoman" value=<%if(p!=null) { %> "<%=Encode.forHtmlAttribute(String.valueOf(p.getManOrWoman()))%>" <%} else { %> "" <%} %> />
<input type="hidden" name="old_abstinenceSupport"
       value=<%if(p!=null) { %> "<%=Encode.forHtml(String.valueOf(p.getAbstinenceSupport()))%>" <%} else { %> "" <%} %> />
<input type="hidden" name="old_exclusiveView"
       value=<%if(p!=null) { %> "<%=Encode.forHtml(String.valueOf(p.getExclusiveView()))%>" <%} else { %> "" <%} %> />
<input type="hidden" name="old_holdingTank"
       value=<%if(p!=null) { %> "<%=Encode.forHtml(String.valueOf(p.isHoldingTank()))%>" <%} else { %> "" <%} %> />
<input type="hidden" name="old_allowBatchAdmission"
       value=<%if(p!=null) { %> "<%=Encode.forHtml(String.valueOf(p.isAllowBatchAdmission()))%>" <%} else { %> "" <%} %> />
<input type="hidden" name="old_allowBatchDischarge"
       value=<%if(p!=null) { %> "<%=Encode.forHtml(String.valueOf(p.isAllowBatchDischarge()))%>" <%} else { %> "" <%} %> />
<input type="hidden" name="old_hic" value=<%if(p!=null) { %> "<%=Encode.forHtmlAttribute(String.valueOf(p.isHic()))%>" <%} else { %> "" <%} %> />
<input type="hidden" name="old_transgender"
       value=<%if(p!=null) { %> "<%=Encode.forHtml(String.valueOf(p.isTransgender()))%>" <%} else { %> "" <%} %> />
<input type="hidden" name="old_firstNation"
       value=<%if(p!=null) { %> "<%=Encode.forHtml(String.valueOf(p.isFirstNation()))%>" <%} else { %> "" <%} %> />
<input type="hidden" name="old_alcohol" value=<%if(p!=null) { %> "<%=Encode.forHtmlAttribute(String.valueOf(p.isAlcohol()))%>" <%} else { %> "" <%} %> />
<input type="hidden" name="old_physicalHealth"
       value=<%if(p!=null) { %> "<%=Encode.forHtml(String.valueOf(p.isPhysicalHealth()))%>" <%} else { %> "" <%} %> />
<input type="hidden" name="old_mentalHealth"
       value=<%if(p!=null) { %> "<%=Encode.forHtml(String.valueOf(p.isMentalHealth()))%>" <%} else { %> "" <%} %> />
<input type="hidden" name="old_housing" value=<%if(p!=null) { %> "<%=Encode.forHtmlAttribute(String.valueOf(p.isHousing()))%>" <%} else { %> "" <%} %> />
<input type="hidden" name="old_facility_id"
       value=<%if(p!=null) { %> "<%=Encode.forHtml(String.valueOf(p.getFacilityId()))%>" <%} else { %> "" <%} %> />
<input type="hidden" name="old_enableEncounterTime"
       value=<%if(p!=null) { %> "<%=Encode.forHtml(String.valueOf(p.getEnableEncounterTime()))%>" <%} else { %> "" <%} %> />
<input type="hidden" name="old_enableEncounterTransportationTime"
       value=<%if(p!=null) { %> "<%=Encode.forHtml(String.valueOf(p.isEnableEncounterTransportationTime()))%>" <%} else { %> "" <%} %> />
<input type="hidden" name="old_enableOCAN" value=<%if(p!=null) { %> "<%=Encode.forHtmlAttribute(String.valueOf(p.isEnableOCAN()))%>" <%} else { %> "" <%} %> />

<c:if test="${not empty id}">
<div class="tabs">
    <table cellpadding="3" cellspacing="0" border="0">
        <tr>
            <th title="Programs">General Information</th>
            <th title="Templates" class="nofocus">
                <a onclick="javascript:clickTab2('General','Vacancy Templates');return false;"
                   href="javascript:void(0)">Vacancy Templates</a>
            </th>
        </tr>
    </table>
</div>
</c:if>
<table width="100%" border="1" cellspacing="2" cellpadding="3">
    <tr class="b">
        <td width="20%">Name:</td>
        <td><input type="text" name="program.name" id="program.name" size="30" maxlength="70" value="<c:out value="${program.name}"/>"/></td>
    </tr>
    <tr class="b">
        <td width="20%">Facility</td>
        <td><select name="program.facilityId" id="program.facilityId">
            <c:forEach var="facility" items="${facilities}">
                <option value="<c:out value="${facility.id}"/>" <c:if test="${program.facilityId == facility.id}">selected</c:if>>
                    <c:out value="${facility.name}"/>
                </option>
            </c:forEach>
        </select></td>
    </tr>
    <tr class="b">
        <td width="20%">Description:</td>
        <td><input type="text" name="program.description" id="program.description" size="30" maxlength="255" value="<c:out value="${program.description}"/>"/></td>
    </tr>
    <tr class="b">
        <td width="20%">Functional Centre:</td>
        <td><select name="program.functionalCentreId" id="program.functionalCentreId">
            <option value="">&nbsp;</option>
            <c:forEach var="functionalCentre" items="${functionalCentres}">
                <option value="<c:out value="${functionalCentre.accountId}"/>"
                        <c:if test="${program.functionalCentreId == functionalCentre.accountId}">selected</c:if>>
                    <c:out value="${functionalCentre.accountId}"/>, <c:out value="${functionalCentre.description}"/></option>
            </c:forEach>
        </select></td>
    </tr>
    <tr class="b">
        <td width="20%">HIC:</td>
        <td><input type="checkbox" name="program.hic" value="true" <c:if test="${program.hic}">checked</c:if>/></td>
    </tr>
    <tr class="b">
        <td width="20%">Address:</td>
        <td><input type="text" name="program.address" id="program.address" size="30" maxlength="255" value="<c:out value="${program.address}"/>"/></td>
    </tr>
    <tr class="b">
        <td width="20%">Phone:</td>
        <td><input type="text" name="program.phone" id="program.phone" size="30" maxlength="25" value="<c:out value="${program.phone}"/>"/></td>
    </tr>
    <tr class="b">
        <td width="20%">Fax:</td>
        <td><input type="text" name="program.fax" id="program.fax" size="30" maxlength="25" value="<c:out value="${program.fax}"/>"/></td>
    </tr>
    <tr class="b">
        <td width="20%">URL:</td>
        <td><input type="text" name="program.url" id="program.url" size="30" maxlength="100" value="<c:out value="${program.url}"/>"/></td>
    </tr>
    <tr class="b">
        <td width="20%">Email:</td>
        <td><input type="text" name="program.email" id="program.email" size="30" maxlength="50" value="<c:out value="${program.email}"/>"/></td>
    </tr>
    <tr class="b">
        <td width="20%">Emergency Number:</td>
        <td><input type="text" name="program.emergencyNumber" id="program.emergencyNumber" size="30" maxlength="25" value="<c:out value="${program.emergencyNumber}"/>"/></td>
    </tr>
    <tr class="b">
        <td width="20%">Type:</td>
        <td><select name="program.type" id="program.type">
            <%-- Keep a type the list does not offer (for example Bed), so saving does not change it. --%>
            <c:if test="${not empty program.type and program.type != 'Service' and program.type != 'External' and program.type != 'community'}">
                <option value="<c:out value="${program.type}"/>" selected><c:out value="${program.type}"/></option>
            </c:if>
            <option value="Service" <c:if test="${program.type == 'Service'}">selected</c:if>>Service</option>
            <caisi:isModuleLoad moduleName="TORONTO_RFQ" reverse="false">
                <option value="External" <c:if test="${program.type == 'External'}">selected</c:if>>External</option>
                <option value="community" <c:if test="${program.type == 'community'}">selected</c:if>>Community</option>
            </caisi:isModuleLoad>
        </select></td>
    </tr>
    <tr class="b">
        <td width="20%">Status:</td>
        <td><select name="program.programStatus" id="program.programStatus">
            <option value="active" <c:if test="${program.programStatus == 'active'}">selected</c:if>>active</option>
            <option value="inactive" <c:if test="${program.programStatus == 'inactive'}">selected</c:if>>inactive</option>
        </select></td>
    </tr>
    <tr class="b">
        <td width="20%">Location:</td>
        <td><input type="text" name="program.location" id="program.location" size="30" maxlength="70" value="<c:out value="${program.location}"/>"/></td>
    </tr>
    <tr class="b">
        <td width="20%">Max Participants:</td>
        <td><input type="text" name="program.maxAllowed" id="program.maxAllowed" size="8" maxlength="8" value="<c:out value="${program.maxAllowed}"/>"/></td>
    </tr>
    <tr class="b">
        <td width="20%">Holding Tank:</td>
        <td><input type="checkbox" name="program.holdingTank" value="true" <c:if test="${program.holdingTank}">checked</c:if>/></td>
    </tr>
    <tr class="b">
        <td width="20%">Allow Batch Admissions:</td>
        <td><input type="checkbox" name="program.allowBatchAdmission" value="true" <c:if test="${program.allowBatchAdmission}">checked</c:if>/></td>
    </tr>
    <tr class="b">
        <td width="20%">Allow Batch Discharges:</td>
        <td><input type="checkbox" name="program.allowBatchDischarge" value="true" <c:if test="${program.allowBatchDischarge}">checked</c:if>/></td>
    </tr>
    <tr class="b">
        <td width="20%">Man or Woman:</td>
        <td><select name="program.manOrWoman" id="program.manOrWoman">
            <option value="">&nbsp;</option>
            <option value="Man" <c:if test="${program.manOrWoman == 'Man'}">selected</c:if>>Man</option>
            <option value="Woman" <c:if test="${program.manOrWoman == 'Woman'}">selected</c:if>>Woman</option>
        </select></td>
    </tr>
    <tr class="b">
        <td width="20%">Transgender:</td>
        <td><input type="checkbox" name="program.transgender" value="true" <c:if test="${program.transgender}">checked</c:if>/></td>
    </tr>
    <tr class="b">
        <td width="20%">First Nation:</td>
        <td><input type="checkbox" name="program.firstNation" value="true" <c:if test="${program.firstNation}">checked</c:if>/></td>
    </tr>
    <tr class="b">
        <td width="20%">Alcohol:</td>
        <td><input type="checkbox" name="program.alcohol" value="true" <c:if test="${program.alcohol}">checked</c:if>/></td>
    </tr>
    <tr class="b">
        <td width="20%">Abstinence Support?</td>
        <td><select name="program.abstinenceSupport" id="program.abstinenceSupport">
            <option value="">&nbsp;</option>
            <option value="Harm Reduction" <c:if test="${program.abstinenceSupport == 'Harm Reduction'}">selected</c:if>>Harm Reduction</option>
            <option value="Abstinence Support" <c:if test="${program.abstinenceSupport == 'Abstinence Support'}">selected</c:if>>Abstinence Support</option>
            <option value="Not Applicable" <c:if test="${program.abstinenceSupport == 'Not Applicable'}">selected</c:if>>Not Applicable</option>
        </select></td>
    </tr>
    <tr class="b">
        <td width="20%">Physical Health:</td>
        <td><input type="checkbox" name="program.physicalHealth" value="true" <c:if test="${program.physicalHealth}">checked</c:if>/></td>
    </tr>
    <tr class="b">
        <td width="20%">Mental Health:</td>
        <td><input type="checkbox" name="program.mentalHealth" value="true" <c:if test="${program.mentalHealth}">checked</c:if>/></td>
    </tr>
    <tr class="b">
        <td width="20%">Housing:</td>
        <td><input type="checkbox" name="program.housing" value="true" <c:if test="${program.housing}">checked</c:if>/></td>
    </tr>
    <tr class="b">
        <td width="20%">Exclusive View:</td>
        <td><select name="program.exclusiveView" id="program.exclusiveView">
            <option value="no" <c:if test="${program.exclusiveView == 'no'}">selected</c:if>>No</option>
            <option value="appointment" <c:if test="${program.exclusiveView == 'appointment'}">selected</c:if>>Appointment View</option>
            <option value="case-management" <c:if test="${program.exclusiveView == 'case-management'}">selected</c:if>>Case-management View</option>
        </select> (Selecting "No" allows users to switch views)</td>
    </tr>
    <tr class="b">
        <td width="20%">Minimum Age (inclusive):</td>
        <td><input type="text" name="program.ageMin" id="program.ageMin" size="8" maxlength="8" value="<c:out value="${program.ageMin}"/>"/></td>
    </tr>
    <tr class="b">
        <td width="20%">Maximum Age (inclusive):</td>
        <td><input type="text" name="program.ageMax" id="program.ageMax" size="8" maxlength="8" value="<c:out value="${program.ageMax}"/>"/></td>
    </tr>
    <tr class="b">
        <td width="20%">Enable Mandatory Encounter Time:</td>
        <td><input type="checkbox" name="program.enableEncounterTime" value="true" <c:if test="${program.enableEncounterTime}">checked</c:if>/></td>
    </tr>
    <tr class="b">
        <td width="20%">Enable Mandatory Transportation Time:</td>
        <td><input type="checkbox" name="program.enableEncounterTransportationTime" value="true" <c:if test="${program.enableEncounterTransportationTime}">checked</c:if>/></td>
    </tr>
    <tr class="b">
        <td width="20%">Email Notification Addresses (csv):</td>
        <td><input type="text" name="program.emailNotificationAddressesCsv" id="program.emailNotificationAddressesCsv" size="50" value="<c:out value="${program.emailNotificationAddressesCsv}"/>"/></td>
    </tr>
    <tr class="b">
        <td width="20%">Enable OCAN:</td>
        <td><input type="checkbox" name="program.enableOCAN" value="true" <c:if test="${program.enableOCAN}">checked</c:if>/></td>
    </tr>
    <tr>
        <td colspan="2"><input type="button" value="Save" onclick="return save()"/>
            <button type="button" onclick="window.history.back();">Cancel</button></td>
    </tr>
</table>

<c:if test="${not empty id}">
<br/>
<div class="tabs">
    <table cellpadding="3" cellspacing="0" border="0">
        <tr>
            <th title="sinatures">Signature</th>
        </tr>
    </table>
</div>
<table width="100%" border="1" cellspacing="2" cellpadding="3">
    <tr class="b">
        <td>&nbsp;</td>
        <td>Provider Name</td>
        <td>Role</td>
        <td>Date</td>
    </tr>
    <tr class="b">
        <td><a href="javascript:void(0)"
               onClick="getProgramSignatures('<c:out value="${id}"/>')"> <img
                alt="View details" src="<c:out value='${ctx}' />/images/details.gif"
                border="0"/> </a></td>
        <td><c:out value="${programFirstSignature.providerName}"/></td>
        <td><c:out value="${programFirstSignature.caisiRoleName}"/></td>
        <td><c:out value="${programFirstSignature.updateDate}"/></td>
    </tr>
</table>
</c:if>
