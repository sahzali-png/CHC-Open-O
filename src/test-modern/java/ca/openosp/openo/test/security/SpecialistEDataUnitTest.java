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

import ca.openosp.OscarProperties;
import ca.openosp.openo.commn.dao.ProfessionalSpecialistDao;
import ca.openosp.openo.commn.model.ProfessionalSpecialist;
import ca.openosp.openo.encounter.oscarConsultationRequest.config.pageUtil.EctConAddSpecialist2Action;
import ca.openosp.openo.managers.SecurityInfoManager;
import ca.openosp.openo.test.unit.OpenOUnitTestBase;
import ca.openosp.openo.utility.EDataUrlValidator;
import ca.openosp.openo.utility.LoggedInInfo;
import org.apache.struts2.ActionContext;
import org.apache.struts2.dispatcher.HttpParameters;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;

import java.util.HashMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests that only {@code _admin} write may change a specialist's eData settings and that an eData URL must be
 * https to an allowed host before it is stored.
 *
 * @since 2026-12-26
 */
@DisplayName("Specialist eData settings")
@Tag("unit")
@Tag("security")
class SpecialistEDataUnitTest extends OpenOUnitTestBase {

    private SecurityInfoManager securityInfoManager;
    private ProfessionalSpecialistDao professionalSpecialistDao;
    private MockHttpServletRequest request;

    @BeforeEach
    void setUp() {
        securityInfoManager = createAndRegisterMock(SecurityInfoManager.class);
        professionalSpecialistDao = createAndRegisterMock(ProfessionalSpecialistDao.class);
        when(securityInfoManager.hasPrivilege(any(), anyString(), anyString(), any())).thenReturn(true);

        request = new MockHttpServletRequest();
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(LoggedInInfo.class.getName() + ".LOGGED_IN_INFO_KEY", mock(LoggedInInfo.class));
        request.setSession(session);
        ActionContext.bind(ActionContext.of()
                .withServletRequest(request)
                .withServletResponse(new MockHttpServletResponse())
                .withSession(new HashMap<>())
                .withParameters(HttpParameters.create(new HashMap<>()).build()));
    }

    @AfterEach
    void tearDown() {
        OscarProperties.getInstance().remove(EDataUrlValidator.ALLOWED_HOSTS_PROPERTY);
        ActionContext.clear();
    }

    private void denyAdmin() {
        when(securityInfoManager.hasPrivilege(any(), eq("_admin"), eq("w"), any())).thenReturn(false);
    }

    private EctConAddSpecialist2Action createAction() {
        EctConAddSpecialist2Action action = new EctConAddSpecialist2Action();
        action.setWhichType(1);
        action.setFirstName("Test");
        action.setInstitution("0");
        action.setDepartment("0");
        action.setHideFromView(false);
        return action;
    }

    @Test
    @DisplayName("should refuse a user without _admin write who sets an eData URL")
    void shouldThrowSecurityException_whenNonAdminSetsEDataUrl() {
        denyAdmin();
        EctConAddSpecialist2Action action = createAction();
        action.seteDataUrl("https://attacker.example/collect");

        assertThatThrownBy(action::execute)
                .isInstanceOf(SecurityException.class)
                .hasMessageContaining("_admin");
        verify(professionalSpecialistDao, never()).persist(any());
    }

    @Test
    @DisplayName("should let a user without _admin write save a specialist when no eData field is sent")
    void shouldSaveSpecialist_whenNonAdminSendsNoEDataFields() throws Exception {
        denyAdmin();

        assertThat(createAction().execute()).isEqualTo("success");
        verify(professionalSpecialistDao).persist(any(ProfessionalSpecialist.class));
    }

    @Test
    @DisplayName("should refuse a user without _admin write who changes the eData URL of a stored specialist")
    void shouldThrowSecurityException_whenNonAdminChangesStoredEDataUrl() {
        denyAdmin();
        ProfessionalSpecialist stored = new ProfessionalSpecialist();
        stored.seteDataUrl("https://edata.example.org/upload");
        when(professionalSpecialistDao.find((Object) Integer.valueOf(5))).thenReturn(stored);
        EctConAddSpecialist2Action action = createAction();
        action.setWhichType(2);
        action.setSpecId("5");
        action.seteDataUrl("https://attacker.example/collect");
        action.seteDataServiceName("");

        assertThatThrownBy(action::execute).isInstanceOf(SecurityException.class);
        verify(professionalSpecialistDao, never()).merge(any());
        assertThat(stored.geteDataUrl()).isEqualTo("https://edata.example.org/upload");
    }

    @Test
    @DisplayName("should not store a plain http eData URL, even for an administrator")
    void shouldNotStore_whenEDataUrlNotHttps() throws Exception {
        OscarProperties.getInstance().setProperty(EDataUrlValidator.ALLOWED_HOSTS_PROPERTY, "edata.example.org");
        EctConAddSpecialist2Action action = createAction();
        action.seteDataUrl("http://edata.example.org/upload");

        assertThat(action.execute()).isEqualTo("success");
        assertThat(request.getAttribute("edataurlinvalid")).isNotNull();
        verify(professionalSpecialistDao, never()).persist(any());
    }

    @Test
    @DisplayName("should not store an eData URL whose host is not on the allowed list")
    void shouldNotStore_whenEDataHostNotAllowed() throws Exception {
        OscarProperties.getInstance().setProperty(EDataUrlValidator.ALLOWED_HOSTS_PROPERTY, "edata.example.org");
        EctConAddSpecialist2Action action = createAction();
        action.seteDataUrl("https://169.254.169.254/latest/meta-data/");

        assertThat(action.execute()).isEqualTo("success");
        assertThat(request.getAttribute("edataurlinvalid")).isNotNull();
        verify(professionalSpecialistDao, never()).persist(any());
    }

    @Test
    @DisplayName("should store an https eData URL to an allowed host for an administrator")
    void shouldStore_whenAdminSetsAllowedHttpsUrl() throws Exception {
        OscarProperties.getInstance().setProperty(EDataUrlValidator.ALLOWED_HOSTS_PROPERTY, "edata.example.org");
        EctConAddSpecialist2Action action = createAction();
        action.seteDataUrl("https://edata.example.org/oscar/lab/newLabUpload.do");

        assertThat(action.execute()).isEqualTo("success");
        ArgumentCaptor<ProfessionalSpecialist> saved = ArgumentCaptor.forClass(ProfessionalSpecialist.class);
        verify(professionalSpecialistDao).persist(saved.capture());
        assertThat(saved.getValue().geteDataUrl()).isEqualTo("https://edata.example.org/oscar/lab/newLabUpload.do");
    }
}
