//CHECKSTYLE:OFF
/**
 * Copyright (c) 2001-2002. Department of Family Medicine, McMaster University. All Rights Reserved.
 * This software is published under the GPL GNU General Public License.
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU General Public License
 * as published by the Free Software Foundation; either version 2
 * of the License, or (at your option) any later version.
 * <p>
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 * <p>
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 59 Temple Place - Suite 330, Boston, MA 02111-1307, USA.
 * <p>
 * This software was written for the
 * Department of Family Medicine
 * McMaster University
 * Hamilton
 * Ontario, Canada
 */


package ca.openosp.openo.provider.web;

import ca.openosp.openo.managers.SecurityInfoManager;
import ca.openosp.openo.utility.SpringUtils;

import java.util.HashMap;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import ca.openosp.openo.commn.model.OscarLog;
import ca.openosp.openo.utility.LoggedInInfo;

import ca.openosp.openo.log.LogAction;

import org.apache.struts2.ActionSupport;
import org.apache.struts2.ServletActionContext;

public class CppPreferences2Action extends ActionSupport {
    HttpServletRequest request = ServletActionContext.getRequest();
    HttpServletResponse response = ServletActionContext.getResponse();


    @Override
    public String execute() {
        // Require the _pref privilege before doing any work for this request.
        SecurityInfoManager privilegeChecker = SpringUtils.getBean(SecurityInfoManager.class);
        if (!privilegeChecker.hasPrivilege(
                LoggedInInfo.getLoggedInInfoFromSession(ServletActionContext.getRequest()), "_pref", "w", null)) {
            throw new SecurityException("missing required sec object (_pref)");
        }

        if ("save".equals(request.getParameter("method"))) {
            return save();
        }
        return view();
    }

    public String view() {
        LoggedInInfo loggedInInfo = LoggedInInfo.getLoggedInInfoFromSession(request);
        CppPreferencesUIBean bean = new CppPreferencesUIBean(loggedInInfo.getLoggedInProviderNo());
        bean.loadValues();
        request.setAttribute("bean", bean);
        return "form";
    }

    public String save() {
        LoggedInInfo loggedInInfo = LoggedInInfo.getLoggedInInfoFromSession(request);
        @SuppressWarnings("unchecked")
        HashMap<String, String[]> parameters = new HashMap<String, String[]>(request.getParameterMap());
        CppPreferencesUIBean bean = new CppPreferencesUIBean(loggedInInfo.getLoggedInProviderNo());
        bean.deserializeParams(parameters);
        bean.saveValues();
        bean.loadValues();

        OscarLog oscarLog = new OscarLog();
        oscarLog.setAction("SAVE_CUSTOM_CPP");
        oscarLog.setContent("");
        oscarLog.setContentId(null);
        oscarLog.setData(bean.toString());
        oscarLog.setDemographicId(null);
        oscarLog.setIp(request.getRemoteAddr());
        oscarLog.setProviderNo(loggedInInfo.getLoggedInProviderNo());
        LogAction.addLogSynchronous(oscarLog);

        request.setAttribute("bean", bean);
        return "exit";
    }
}
