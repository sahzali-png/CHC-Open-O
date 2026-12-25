//CHECKSTYLE:OFF
/**
 * Copyright (c) 2005, 2009 IBM Corporation and others.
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
 * Contributors:
 * <Quatro Group Software Systems inc.>  <OSCAR Team>
 */
package ca.openosp.openo.www.lookup;

import ca.openosp.openo.managers.SecurityInfoManager;
import ca.openosp.openo.utility.LoggedInInfo;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;


import ca.openosp.openo.model.LookupCodeValue;
import ca.openosp.openo.services.LookupManager;

import org.apache.struts2.ActionSupport;
import org.apache.struts2.ServletActionContext;
import ca.openosp.openo.utility.SpringUtils;

public class LookupTableList2Action extends ActionSupport {
    HttpServletRequest request = ServletActionContext.getRequest();
    HttpServletResponse response = ServletActionContext.getResponse();

    private LookupManager lookupManager = SpringUtils.getBean(LookupManager.class);

    public void setLookupManager(LookupManager lookupManager) {
        this.lookupManager = lookupManager;
    }

    public String execute() {
        // Require the _admin,_admin.lookupFieldEditor privilege before doing any work for this request.
        SecurityInfoManager privilegeChecker = SpringUtils.getBean(SecurityInfoManager.class);
        if (!privilegeChecker.hasPrivilege(
                LoggedInInfo.getLoggedInInfoFromSession(ServletActionContext.getRequest()), "_admin,_admin.lookupFieldEditor", "w", null)) {
            throw new SecurityException("missing required sec object (_admin,_admin.lookupFieldEditor)");
        }

        return list();
    }

    private String list() {
        String tableId = "FCT";
        List lst = lookupManager.LoadCodeList(tableId, true, null, null);

        for (int i = 0; i < lst.size(); i++) {
            LookupCodeValue lkv = (LookupCodeValue) lst.get(i);
            List l1 = lookupManager.LoadCodeList("LKT", true, lkv.getCode(), null, null);
            lkv.setAssociates(l1);
        }
        this.setModules(lst);
        return "list";
    }

    private List modules;

    public List getModules() {
        return modules;
    }

    public void setModules(List modules) {
        this.modules = modules;
    }
}
