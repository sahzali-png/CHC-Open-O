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


package ca.openosp.openo.encounter.oscarConsultationRequest.config.pageUtil;


import org.apache.struts2.interceptor.parameter.StrutsParameter;
import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.Logger;
import ca.openosp.openo.commn.dao.ProfessionalSpecialistDao;
import ca.openosp.openo.commn.model.ProfessionalSpecialist;
import ca.openosp.openo.managers.SecurityInfoManager;
import ca.openosp.openo.utility.EDataUrlValidator;
import ca.openosp.openo.utility.LoggedInInfo;
import ca.openosp.openo.utility.MiscUtils;
import ca.openosp.openo.utility.SpringUtils;

import ca.openosp.OscarProperties;

import org.apache.struts2.ActionSupport;
import org.apache.struts2.ServletActionContext;

public class EctConAddSpecialist2Action extends ActionSupport {
    HttpServletRequest request = ServletActionContext.getRequest();
    HttpServletResponse response = ServletActionContext.getResponse();


    private static final Logger logger = MiscUtils.getLogger();

    private ProfessionalSpecialistDao professionalSpecialistDao = (ProfessionalSpecialistDao) SpringUtils.getBean(ProfessionalSpecialistDao.class);
    private final SecurityInfoManager securityInfoManager = SpringUtils.getBean(SecurityInfoManager.class);

    @Override
    public String execute()
            throws ServletException, IOException {

        LoggedInInfo loggedInInfo = LoggedInInfo.getLoggedInInfoFromSession(request);
        if (!securityInfoManager.hasPrivilege(loggedInInfo, "_con", "w", null)) {
            throw new SecurityException("missing required sec object (_con)");
        }

        ProfessionalSpecialist professionalSpecialist = null;
        //EctConAddSpecialistForm addSpecailistForm = (EctConAddSpecialistForm) form;

        int whichType = this.getwhichType();
        if (whichType == 1) //create
        {
            professionalSpecialist = new ProfessionalSpecialist();
            if (!checkEDataFields(loggedInInfo, professionalSpecialist)) {
                return SUCCESS;
            }
            populateFields(professionalSpecialist);
            if (professionalSpecialist.getReferralNo() != null && professionalSpecialist.getReferralNo().length() > 0) {
                if (referralNoValid(professionalSpecialist.getReferralNo())) {
                    if (referralNoInUse(professionalSpecialist.getReferralNo())) {
                        request.setAttribute("refnoinuse", true);
                        return SUCCESS;
                    }
                } else {
                    request.setAttribute("refnoinvalid", true);
                    return SUCCESS;
                }
            }
            professionalSpecialistDao.persist(professionalSpecialist);
        } else if (whichType == 2) // update
        {
            request.setAttribute("upd", true);

            Integer specId = Integer.parseInt(this.getSpecId());
            professionalSpecialist = professionalSpecialistDao.find(specId);
            if (professionalSpecialist == null) {
                throw new SecurityException("specialist not found");
            }
            if (!checkEDataFields(loggedInInfo, professionalSpecialist)) {
                return SUCCESS;
            }
            populateFields(professionalSpecialist);
            if (professionalSpecialist.getReferralNo() != null && professionalSpecialist.getReferralNo().length() > 0) {
                if (referralNoValid(professionalSpecialist.getReferralNo())) {
                    if (referralNoInUse(professionalSpecialist.getReferralNo(), specId)) {
                        request.setAttribute("refnoinuse", true);
                        return SUCCESS;
                    }
                } else {
                    request.setAttribute("refnoinvalid", true);
                    return SUCCESS;
                }
            }
            professionalSpecialistDao.merge(professionalSpecialist);

            EctConConstructSpecialistsScriptsFile constructSpecialistsScriptsFile = new EctConConstructSpecialistsScriptsFile();
            constructSpecialistsScriptsFile.makeString(request.getLocale());
        } else {
            logger.error("missed a case, whichType=" + whichType);
        }

        this.resetForm();

        String added = "" + professionalSpecialist.getFirstName() + " " + professionalSpecialist.getLastName();
        request.setAttribute("Added", added);
        return SUCCESS;
    }

    /**
     * Checks the submitted eData fields (URL, OSCAR key, service key and service name) before they are stored.
     *
     * <p>The server posts consultation data to the eData URL, so only a user holding {@code _admin} write may
     * change these fields; for anyone else a submitted value that differs from the stored one is refused. A
     * changed, non-blank URL must also pass {@link EDataUrlValidator#validateForStorage(String)}.</p>
     *
     * @param loggedInInfo LoggedInInfo the current user's session information
     * @param existing ProfessionalSpecialist the stored specialist, or a new empty one when creating
     * @return boolean true if the fields may be stored; false if the URL is not acceptable, in which case the
     *         request attribute {@code edataurlinvalid} is set for the page
     * @throws SecurityException if a user without {@code _admin} write tries to change an eData field
     */
    private boolean checkEDataFields(LoggedInInfo loggedInInfo, ProfessionalSpecialist existing) {
        if (!eDataFieldsSubmitted()) {
            return true;
        }
        boolean urlChanged = changed(this.geteDataUrl(), existing.geteDataUrl());
        boolean anyChanged = urlChanged
                || changed(this.geteDataOscarKey(), existing.geteDataOscarKey())
                || changed(this.geteDataServiceKey(), existing.geteDataServiceKey())
                || changed(this.geteDataServiceName(), existing.geteDataServiceName());
        if (!anyChanged) {
            return true;
        }
        if (!securityInfoManager.hasPrivilege(loggedInInfo, "_admin", "w", null)) {
            throw new SecurityException("missing required sec object (_admin) to change specialist eData settings");
        }
        if (urlChanged && StringUtils.isNotBlank(this.geteDataUrl())) {
            try {
                EDataUrlValidator.validateForStorage(this.geteDataUrl());
            } catch (SecurityException e) {
                logger.warn("Refused specialist eData URL: " + e.getMessage());
                request.setAttribute("edataurlinvalid", e.getMessage());
                return false;
            }
        }
        return true;
    }

    /**
     * Tells whether the request carried any of the eData fields.
     *
     * @return boolean true if at least one eData parameter was submitted
     */
    private boolean eDataFieldsSubmitted() {
        return eDataUrl != null || eDataOscarKey != null || eDataServiceKey != null || eDataServiceName != null;
    }

    private static boolean changed(String submitted, String stored) {
        return !StringUtils.trimToEmpty(submitted).equals(StringUtils.trimToEmpty(stored));
    }

    private boolean referralNoInUse(String referralNo) {
        return professionalSpecialistDao.getByReferralNo(referralNo) != null;
    }

    private boolean referralNoInUse(String referralNo, Integer specId) {
        ProfessionalSpecialist specialist = professionalSpecialistDao.getByReferralNo(referralNo);
        return (specialist != null && (specialist.getId().intValue() != specId.intValue()));
    }

    private boolean referralNoValid(String referralNo) {

        String pattern = OscarProperties.getInstance().getProperty("referral_no.pattern", "^[a-zA-Z0-9]*$");

        try {
            if (referralNo.matches(pattern))
                return true;
        } catch (Exception e) {
            MiscUtils.getLogger().info("Specified referral number invalid (" + referralNo + ")", e);
        }

        return false;
    }

    private void populateFields(ProfessionalSpecialist professionalSpecialist) {
        professionalSpecialist.setFirstName(this.getFirstName());
        professionalSpecialist.setLastName(this.getLastName());
        professionalSpecialist.setProfessionalLetters(this.getProLetters());

        professionalSpecialist.setStreetAddressFromForm(this.getAddress());

        professionalSpecialist.setPhoneNumber(this.getPhone());
        professionalSpecialist.setFaxNumber(this.getFax());
        professionalSpecialist.setWebSite(this.getWebsite());
        professionalSpecialist.setEmailAddress(this.getEmail());
        professionalSpecialist.setSpecialtyType(this.getSpecType());
        // eData fields are only replaced when the form sent them; the page leaves them out for users
        // without _admin write (see checkEDataFields), and the stored values are then kept
        if (eDataFieldsSubmitted()) {
            professionalSpecialist.seteDataUrl(StringUtils.trimToNull(this.geteDataUrl()));
            professionalSpecialist.seteDataOscarKey(this.geteDataOscarKey());
            professionalSpecialist.seteDataServiceKey(this.geteDataServiceKey());
            professionalSpecialist.seteDataServiceName(this.geteDataServiceName());
        }
        professionalSpecialist.setAnnotation(this.getAnnotation());
        professionalSpecialist.setReferralNo(this.getReferralNo());
        professionalSpecialist.setInstitutionId(Integer.parseInt(this.getInstitution()));
        professionalSpecialist.setDepartmentId(Integer.parseInt(this.getDepartment()));
        professionalSpecialist.setPrivatePhoneNumber(this.getPrivatePhoneNumber());
        professionalSpecialist.setCellPhoneNumber(this.getCellPhoneNumber());
        professionalSpecialist.setPagerNumber(this.getPagerNumber());
        professionalSpecialist.setSalutation(this.getSalutation());
        professionalSpecialist.setHideFromView(this.getHideFromView());
        professionalSpecialist.setEformId(this.getEformId());
    }

    String fName;
    String lName;
    String proLetters;
    String address;
    String phone;
    String fax;
    String website;
    String email;
    String specType;
    String transType;
    String specId;
    int whichType;
    String eDataUrl;
    String eDataOscarKey;
    String eDataServiceKey;
    String eDataServiceName;
    String annotation;
    String institution;
    String department;
    String privatePhoneNumber;
    String cellPhoneNumber;
    String pagerNumber;
    String salutation;
    Boolean hideFromView;
    Integer eformId;

    private String referralNo;

    public int getwhichType() {
        return whichType;
    }

    public String getTransType() {
        if (transType == null) transType = new String();
        return transType;
    }

    @StrutsParameter
    public void setTransType(String str) {
        transType = str;
    }

    public String getFirstName() {
        if (fName == null) fName = new String();
        return fName;
    }

    @StrutsParameter
    public void setFirstName(String str) {
        fName = str;
    }

    public String getLastName() {
        if (lName == null) lName = new String();
        return lName;
    }

    @StrutsParameter
    public void setLastName(String str) {
        lName = str;
    }

    public String getProLetters() {
        if (proLetters == null) proLetters = new String();
        return proLetters;
    }

    @StrutsParameter
    public void setProLetters(String str) {
        proLetters = str;
    }

    public String getAddress() {
        if (address == null) address = new String();
        return address;
    }

    @StrutsParameter
    public void setAddress(String str) {
        address = str;
    }

    public String getPhone() {
        if (phone == null) phone = new String();
        return phone;
    }

    @StrutsParameter
    public void setPhone(String str) {
        phone = str;
    }

    public String getFax() {
        if (fax == null) fax = new String();
        return fax;
    }

    @StrutsParameter
    public void setFax(String str) {
        fax = str;
    }

    public String getWebsite() {
        if (website == null) website = new String();
        return website;
    }

    @StrutsParameter
    public void setWebsite(String str) {
        website = str;
    }

    public String getEmail() {
        if (email == null) email = new String();
        return email;
    }

    @StrutsParameter
    public void setEmail(String str) {
        email = str;
    }

    public String getSpecType() {
        if (specType == null) specType = new String();
        return specType;
    }

    @StrutsParameter
    public void setSpecType(String str) {
        specType = str;
    }

    public String getSpecId() {
        if (specId == null) specId = new String();
        return specId;
    }

    @StrutsParameter
    public void setSpecId(String str) {
        specId = str;
    }

    public void reset() {
        resetForm();
    }

    public void resetForm() {
        fName = null;
        lName = null;
        proLetters = null;
        address = null;
        phone = null;
        fax = null;
        website = null;
        email = null;
        specType = null;
        transType = null;
        specId = null;
        eDataUrl = null;
        eDataOscarKey = null;
        eDataServiceKey = null;
        annotation = null;
        referralNo = null;
        privatePhoneNumber = null;
        cellPhoneNumber = null;
        pagerNumber = null;
        salutation = null;
        whichType = 0;
    }

    /**
     * Returns the whichType.
     *
     * @return int
     */
    public int getWhichType() {
        return whichType;
    }

    /**
     * Sets the whichType.
     *
     * @param whichType The whichType to set
     */
    @StrutsParameter
    public void setWhichType(int whichType) {
        this.whichType = whichType;
    }

    public String geteDataUrl() {
        return eDataUrl;
    }

    @StrutsParameter
    public void seteDataUrl(String eDataUrl) {
        this.eDataUrl = eDataUrl;
    }

    public String geteDataOscarKey() {
        return eDataOscarKey;
    }

    @StrutsParameter
    public void seteDataOscarKey(String eDataOscarKey) {
        this.eDataOscarKey = eDataOscarKey;
    }

    public String geteDataServiceKey() {
        return eDataServiceKey;
    }

    @StrutsParameter
    public void seteDataServiceKey(String eDataServiceKey) {
        this.eDataServiceKey = eDataServiceKey;
    }

    public String geteDataServiceName() {
        return eDataServiceName;
    }

    @StrutsParameter
    public void seteDataServiceName(String eDataServiceName) {
        this.eDataServiceName = eDataServiceName;
    }

    public String getAnnotation() {
        return annotation;
    }

    @StrutsParameter
    public void setAnnotation(String annotation) {
        this.annotation = annotation;
    }

    @StrutsParameter
    public void setReferralNo(String referralNo) {
        this.referralNo = referralNo;
    }

    public String getReferralNo() {
        return referralNo;
    }

    public String getInstitution() {
        return institution;
    }

    @StrutsParameter
    public void setInstitution(String institution) {
        this.institution = institution;
    }

    public String getDepartment() {
        return department;
    }

    @StrutsParameter
    public void setDepartment(String department) {
        this.department = department;
    }

    public String getPrivatePhoneNumber() {
        return privatePhoneNumber;
    }

    @StrutsParameter
    public void setPrivatePhoneNumber(String privatePhoneNumber) {
        this.privatePhoneNumber = privatePhoneNumber;
    }

    public String getCellPhoneNumber() {
        return cellPhoneNumber;
    }

    @StrutsParameter
    public void setCellPhoneNumber(String cellPhoneNumber) {
        this.cellPhoneNumber = cellPhoneNumber;
    }

    public String getPagerNumber() {
        return pagerNumber;
    }

    @StrutsParameter
    public void setPagerNumber(String pagerNumber) {
        this.pagerNumber = pagerNumber;
    }

    public String getSalutation() {
        return salutation;
    }

    @StrutsParameter
    public void setSalutation(String salutation) {
        this.salutation = salutation;
    }

    public Boolean getHideFromView() {
        return hideFromView;
    }

    @StrutsParameter
    public void setHideFromView(Boolean hideFromView) {
        this.hideFromView = hideFromView;
    }

    public Integer getEformId() {
        return eformId;
    }

    @StrutsParameter
    public void setEformId(Integer eformId) {
        this.eformId = eformId;
    }

}
