<%--

    Copyright (c) 2001-2002. Department of Family Medicine, McMaster University. All Rights Reserved.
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

    This software was written for the
    Department of Family Medicine
    McMaster University
    Hamilton
    Ontario, Canada

--%>
<!DOCTYPE HTML PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN"
"http://www.w3.org/TR/html4/loose.dtd">
<%-- This JSP is the first page you see when you enter 'report by template' --%>
<%@ taglib uri="/WEB-INF/security.tld" prefix="security" %>
<%
    String roleName$ = (String) session.getAttribute("userrole") + "," + (String) session.getAttribute("user");
    boolean authed = true;
%>
<security:oscarSec roleName="<%=roleName$%>"
                   objectName="_admin,_admin.misc,_admin.flowsheet" rights="r" reverse="<%=true%>">
    <%authed = false; %>
    <%response.sendRedirect(request.getContextPath() + "/securityError.jsp?type=_admin&type=_admin.misc&type=_admin.flowsheet");%>
</security:oscarSec>
<%
    if (!authed) {
        return;
    }
%>


<%@ page import="java.util.*,ca.openosp.openo.report.reportByTemplate.*" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>


<%@ page import="org.apache.commons.fileupload2.core.DiskFileItem" %>
<%@ page import="org.apache.commons.fileupload2.core.DiskFileItemFactory" %>
<%@ page import="org.apache.commons.fileupload2.core.FileUploadException" %>
<%@ page import="org.apache.commons.fileupload2.jakarta.servlet6.JakartaServletDiskFileUpload" %>
<%@ page import="java.io.File" %>
<%@ page import="java.io.StringWriter" %>
<%@ page import="ca.openosp.openo.encounter.oscarMeasurements.MeasurementTemplateFlowSheetConfig" %>
<%@ page import="ca.openosp.openo.encounter.oscarMeasurements.MeasurementFlowSheet" %>
<%@ page import="ca.openosp.openo.commn.model.Flowsheet" %>
<%@ page import="ca.openosp.openo.commn.dao.FlowsheetDao" %>
<%@ page import="ca.openosp.openo.utility.SpringUtils" %>

<%
    // Flowsheet definitions are small XML files; keep them in memory and cap the request size
    JakartaServletDiskFileUpload upload = new JakartaServletDiskFileUpload(DiskFileItemFactory.builder().get());
    upload.setMaxFileSize(5L * 1024 * 1024);
    upload.setMaxSize(5L * 1024 * 1024);

    try {
        // Parse the request
        List<DiskFileItem> items = upload.parseRequest(request);
        // Process the uploaded items
        Iterator<DiskFileItem> iter = items.iterator();
        while (iter.hasNext()) {
            DiskFileItem item = iter.next();

            if (item.isFormField()) {
            } else {
                String contents = item.getString(java.nio.charset.StandardCharsets.UTF_8);

                //validate the data
                //TODO: make sure no duplicates
                MeasurementFlowSheet fs = null;
                fs = MeasurementTemplateFlowSheetConfig.getInstance().validateFlowsheet(contents);
                if (fs != null) {
                    //save to db
                    Flowsheet f = new Flowsheet();
                    f.setContent(contents);
                    f.setCreatedDate(new java.util.Date());
                    f.setEnabled(true);
                    f.setExternal(false);
                    f.setName(fs.getName());

                    FlowsheetDao flowsheetDao = (FlowsheetDao) SpringUtils.getBean(FlowsheetDao.class);
                    flowsheetDao.persist(f);
                    MeasurementTemplateFlowSheetConfig.getInstance().reloadFlowsheets();
                } else {
                    //error
                }
            }
        }
    } catch (FileUploadException e) {

    } catch (Exception e) {

    }

    response.sendRedirect("manageFlowsheets.jsp");
%>
