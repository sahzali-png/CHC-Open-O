//CHECKSTYLE:OFF
/**
 * Copyright (c) 2005-2012. Centre for Research on Inner City Health, St. Michael's Hospital, Toronto. All Rights Reserved.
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
 * This software was written for
 * Centre for Research on Inner City Health, St. Michael's Hospital,
 * Toronto, Ontario, Canada
 */

package ca.openosp.openo.casemgmt.web;

import ca.openosp.openo.managers.SecurityInfoManager;
import ca.openosp.openo.utility.LoggedInInfo;

import org.apache.struts2.ActionSupport;

import org.apache.logging.log4j.Logger;
import org.apache.struts2.ServletActionContext;
import ca.openosp.openo.casemgmt.model.ClientImage;
import ca.openosp.openo.casemgmt.service.ClientImageManager;
import ca.openosp.openo.utility.MiscUtils;
import ca.openosp.openo.utility.PathValidationUtils;
import ca.openosp.openo.utility.SpringUtils;

import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.File;
import java.nio.file.Files;
import java.util.List;
import org.apache.struts2.action.UploadedFilesAware;
import org.apache.struts2.dispatcher.multipart.UploadedFile;

public class ClientImage2Action extends ActionSupport implements UploadedFilesAware {
    HttpServletRequest request = ServletActionContext.getRequest();
    HttpServletResponse response = ServletActionContext.getResponse();

    private UploadedFile clientImage;
    private File clientImageOnDisk;
    private String clientImageFileName;

    private static Logger log = MiscUtils.getLogger();

    private ClientImageManager clientImageManager = SpringUtils.getBean(ClientImageManager.class);

    @Override
    public void withUploadedFiles(List<UploadedFile> uploadedFiles) {
        if (!uploadedFiles.isEmpty()) {
            this.clientImage = uploadedFiles.get(0);
            this.clientImageOnDisk = PathValidationUtils.toFile(clientImage);
            this.clientImageFileName = clientImage.getOriginalName();
        }
    }

    // Execute on struts action call
    public String execute() {
        // Require the _demographic privilege before doing any work for this request.
        SecurityInfoManager privilegeChecker = SpringUtils.getBean(SecurityInfoManager.class);
        if (!privilegeChecker.hasPrivilege(
                LoggedInInfo.getLoggedInInfoFromSession(ServletActionContext.getRequest()), "_demographic", "w", null)) {
            throw new SecurityException("missing required sec object (_demographic)");
        }

        return saveImage();
    }

    public String saveImage() {
        HttpSession session = request.getSession(true);
        String id = (String) session.getAttribute("clientId");

        log.info("client image upload: id=" + id);

        // Get file extension from original filename
        String type = null;
        if (clientImageFileName != null && clientImageFileName.contains(".")) {
            type = clientImageFileName.substring(clientImageFileName.lastIndexOf('.') + 1).toLowerCase();
        }

        log.info("extension = " + type);

        // Ensure that the upload directory is correct and create a new image object that will be saved to the client
        try {
            // Validate that the uploaded file is in an allowed temp directory
            if (!PathValidationUtils.isInAllowedTempDirectory(clientImageOnDisk)) {
                throw new IllegalArgumentException("Invalid file path: " + clientImageOnDisk.getPath());
            }

            // Re-validate at point of use for static analysis visibility
            File validatedImage = PathValidationUtils.validateUpload(clientImageOnDisk);
            byte[] imageData = Files.readAllBytes(validatedImage.toPath());

            ClientImage clientImageObj = new ClientImage();
            clientImageObj.setDemographic_no(Integer.parseInt(id));
            clientImageObj.setImage_data(imageData);
            clientImageObj.setImage_type(type);

            clientImageManager.saveClientImage(clientImageObj);

        } catch (Exception e) {
            log.error("Error saving image", e);
            addActionError("Error saving image.");
            return ERROR;
        }

        request.setAttribute("success", true);
        return SUCCESS;
    }
}
