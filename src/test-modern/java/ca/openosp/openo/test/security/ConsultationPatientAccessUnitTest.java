/**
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
 */
package ca.openosp.openo.test.security;

import ca.openosp.openo.commn.dao.ClinicDAO;
import ca.openosp.openo.commn.dao.ConsultationRequestDao;
import ca.openosp.openo.commn.dao.DemographicContactDao;
import ca.openosp.openo.commn.dao.EFormDataDao;
import ca.openosp.openo.commn.dao.FaxConfigDao;
import ca.openosp.openo.commn.dao.FaxJobDao;
import ca.openosp.openo.commn.model.ConsultationRequest;
import ca.openosp.openo.commn.model.EFormData;
import ca.openosp.openo.documentManager.DocumentAttachmentManager;
import ca.openosp.openo.encounter.oscarConsultationRequest.pageUtil.EctConsultationFormFax2Action;
import ca.openosp.openo.encounter.oscarConsultationRequest.pageUtil.EctConsultationFormRequest2Action;
import ca.openosp.openo.managers.ConsultationManager;
import ca.openosp.openo.managers.DigitalSignatureManager;
import ca.openosp.openo.managers.FaxManager;
import ca.openosp.openo.managers.NioFileManager;
import ca.openosp.openo.managers.SecurityInfoManager;
import ca.openosp.openo.test.unit.OpenOUnitTestBase;
import ca.openosp.openo.utility.LoggedInInfo;
import org.apache.struts2.ActionContext;
import org.apache.struts2.dispatcher.HttpParameters;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;

import java.util.HashMap;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Tests that the consultation request and consultation fax actions take the patient from the stored
 * consultation, refuse a posted patient that does not match it, and refuse patients the user may not access.
 *
 * @since 2026-12-26
 */
@DisplayName("Consultation request and fax: patient-level checks")
@Tag("unit")
@Tag("security")
class ConsultationPatientAccessUnitTest extends OpenOUnitTestBase {

    private static final int STORED_PATIENT = 42;
    private static final int OTHER_PATIENT = 77;
    private static final int CONSULT_ID = 9;

    private SecurityInfoManager securityInfoManager;
    private ConsultationRequestDao consultationRequestDao;
    private ConsultationManager consultationManager;
    private DocumentAttachmentManager documentAttachmentManager;
    private EFormDataDao eFormDataDao;
    private FaxJobDao faxJobDao;
    private LoggedInInfo loggedInInfo;

    @BeforeEach
    void setUp() {
        securityInfoManager = createAndRegisterMock(SecurityInfoManager.class);
        consultationRequestDao = createAndRegisterMock(ConsultationRequestDao.class);
        consultationManager = createAndRegisterMock(ConsultationManager.class);
        documentAttachmentManager = createAndRegisterMock(DocumentAttachmentManager.class);
        eFormDataDao = createAndRegisterMock(EFormDataDao.class);
        faxJobDao = createAndRegisterMock(FaxJobDao.class);
        createAndRegisterMock(FaxManager.class);
        createAndRegisterMock(DigitalSignatureManager.class);
        createAndRegisterMock(DemographicContactDao.class);
        createAndRegisterMock(FaxConfigDao.class);
        createAndRegisterMock(ClinicDAO.class);
        createAndRegisterMock(NioFileManager.class);

        lenient().when(securityInfoManager.hasPrivilege(any(), anyString(), anyString(), any())).thenReturn(true);
        lenient().when(securityInfoManager.hasPrivilege(any(), anyString(), anyString(), anyInt())).thenReturn(true);
        lenient().when(securityInfoManager.isAllowedAccessToPatientRecord(any(), any())).thenReturn(true);

        ConsultationRequest stored = new ConsultationRequest();
        stored.setDemographicId(STORED_PATIENT);
        lenient().when(consultationRequestDao.find((Object) Integer.valueOf(CONSULT_ID))).thenReturn(stored);
        lenient().when(consultationRequestDao.find(CONSULT_ID)).thenReturn(stored);

        loggedInInfo = mock(LoggedInInfo.class);
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(LoggedInInfo.class.getName() + ".LOGGED_IN_INFO_KEY", loggedInInfo);
        request.setSession(session);
        ActionContext.bind(ActionContext.of()
                .withServletRequest(request)
                .withServletResponse(new MockHttpServletResponse())
                .withSession(new HashMap<>())
                .withParameters(HttpParameters.create(new HashMap<>()).build()));
    }

    @AfterEach
    void tearDown() {
        ActionContext.clear();
    }

    private void lockPatient(int demographicNo) {
        when(securityInfoManager.isAllowedAccessToPatientRecord(any(), eq(demographicNo))).thenReturn(false);
    }

    private EctConsultationFormRequest2Action requestAction(String submission, String requestId, String demographicNo) {
        EctConsultationFormRequest2Action action = new EctConsultationFormRequest2Action();
        action.setSubmission(submission);
        action.setRequestId(requestId);
        action.setDemographicNo(demographicNo);
        return action;
    }

    @Nested
    @DisplayName("consultation request")
    class Request {

        @Test
        @DisplayName("should refuse an update whose posted patient differs from the stored consultation")
        void shouldThrowSecurityException_whenUpdatePatientMismatch() {
            EctConsultationFormRequest2Action action = requestAction("Update Consultation Request",
                    String.valueOf(CONSULT_ID), String.valueOf(OTHER_PATIENT));

            assertThatThrownBy(action::execute)
                    .isInstanceOf(SecurityException.class)
                    .hasMessageContaining("does not match");
            verify(consultationManager, never()).archiveConsultationRequest(anyInt());
        }

        @Test
        @DisplayName("should refuse an update of a consultation whose patient is locked for the user")
        void shouldThrowSecurityException_whenUpdatePatientLocked() {
            lockPatient(STORED_PATIENT);
            EctConsultationFormRequest2Action action = requestAction("Update Consultation Request And Fax",
                    String.valueOf(CONSULT_ID), String.valueOf(STORED_PATIENT));

            assertThatThrownBy(action::execute)
                    .isInstanceOf(SecurityException.class)
                    .hasMessageContaining("patient access denied");
            verify(consultationManager, never()).archiveConsultationRequest(anyInt());
        }

        @Test
        @DisplayName("should refuse an update of a consultation that does not exist")
        void shouldThrowSecurityException_whenConsultationMissing() {
            EctConsultationFormRequest2Action action = requestAction("Update Consultation Request",
                    "12345", String.valueOf(STORED_PATIENT));

            assertThatThrownBy(action::execute).isInstanceOf(SecurityException.class);
            verify(consultationManager, never()).archiveConsultationRequest(anyInt());
        }

        @Test
        @DisplayName("should refuse a print preview whose posted patient differs from the stored consultation")
        void shouldThrowSecurityException_whenPreviewPatientMismatch() throws Exception {
            EctConsultationFormRequest2Action action = requestAction("And Print Preview",
                    String.valueOf(CONSULT_ID), String.valueOf(OTHER_PATIENT));

            assertThatThrownBy(action::execute).isInstanceOf(SecurityException.class);
            verify(documentAttachmentManager, never()).renderConsultationFormWithAttachments(any(), any());
        }

        @Test
        @DisplayName("should refuse a new consultation for a patient locked for the user")
        void shouldThrowSecurityException_whenNewRequestPatientLocked() {
            lockPatient(OTHER_PATIENT);
            EctConsultationFormRequest2Action action = requestAction("Submit Consultation Request",
                    "", String.valueOf(OTHER_PATIENT));

            assertThatThrownBy(action::execute)
                    .isInstanceOf(SecurityException.class)
                    .hasMessageContaining("patient access denied");
            verify(consultationRequestDao, never()).persist(any());
        }

        @Test
        @DisplayName("should refuse fax or e-send of a consultation that was not saved in the same request")
        void shouldThrowSecurityException_whenFaxWithoutSave() {
            EctConsultationFormRequest2Action action = requestAction("And Fax",
                    String.valueOf(CONSULT_ID), String.valueOf(STORED_PATIENT));

            assertThatThrownBy(action::execute).isInstanceOf(SecurityException.class);
        }

        @Test
        @DisplayName("should refuse an eForm attachment that belongs to another patient, before saving")
        void shouldThrowSecurityException_whenEFormOfOtherPatient() {
            EFormData otherPatientsForm = new EFormData();
            otherPatientsForm.setDemographicId(OTHER_PATIENT);
            when(eFormDataDao.find((Object) Integer.valueOf(555))).thenReturn(otherPatientsForm);
            EctConsultationFormRequest2Action action = requestAction("Update Consultation Request",
                    String.valueOf(CONSULT_ID), String.valueOf(STORED_PATIENT));
            action.seteFormNo(new String[]{"555"});

            assertThatThrownBy(action::execute)
                    .isInstanceOf(SecurityException.class)
                    .hasMessageContaining("eForm");
            verify(consultationManager, never()).archiveConsultationRequest(anyInt());
        }
    }

    @Nested
    @DisplayName("consultation fax")
    class Fax {

        private EctConsultationFormFax2Action faxAction(String requestId, String demographicNo) {
            EctConsultationFormFax2Action action = new EctConsultationFormFax2Action();
            action.setRequestId(requestId);
            action.setDemographicNo(demographicNo);
            return action;
        }

        @Test
        @DisplayName("should refuse to fax a consultation for a posted patient that differs from the stored one")
        void shouldThrowSecurityException_whenFaxPatientMismatch() throws Exception {
            EctConsultationFormFax2Action action = faxAction(String.valueOf(CONSULT_ID), String.valueOf(OTHER_PATIENT));

            assertThatThrownBy(action::execute)
                    .isInstanceOf(SecurityException.class)
                    .hasMessageContaining("does not match");
            verify(documentAttachmentManager, never()).renderConsultationFormWithAttachments(any(), any());
            verifyNoInteractions(faxJobDao);
        }

        @Test
        @DisplayName("should refuse to fax a consultation whose patient is locked for the user")
        void shouldThrowSecurityException_whenFaxPatientLocked() throws Exception {
            lockPatient(STORED_PATIENT);
            EctConsultationFormFax2Action action = faxAction(String.valueOf(CONSULT_ID), String.valueOf(STORED_PATIENT));

            assertThatThrownBy(action::execute)
                    .isInstanceOf(SecurityException.class)
                    .hasMessageContaining("patient access denied");
            verify(documentAttachmentManager, never()).renderConsultationFormWithAttachments(any(), any());
            verifyNoInteractions(faxJobDao);
        }

        @Test
        @DisplayName("should refuse to fax without the fax right")
        void shouldThrowSecurityException_whenFaxRightMissing() throws Exception {
            when(securityInfoManager.hasPrivilege(any(), eq("_fax"), eq("w"), any())).thenReturn(false);
            EctConsultationFormFax2Action action = faxAction(String.valueOf(CONSULT_ID), String.valueOf(STORED_PATIENT));

            assertThatThrownBy(action::execute)
                    .isInstanceOf(SecurityException.class)
                    .hasMessageContaining("_fax");
            verifyNoInteractions(faxJobDao);
        }

        @Test
        @DisplayName("should refuse to fax a consultation that does not exist")
        void shouldThrowSecurityException_whenFaxConsultationMissing() throws Exception {
            EctConsultationFormFax2Action action = faxAction("12345", String.valueOf(STORED_PATIENT));

            assertThatThrownBy(action::execute).isInstanceOf(SecurityException.class);
            verifyNoInteractions(faxJobDao);
        }
    }
}
