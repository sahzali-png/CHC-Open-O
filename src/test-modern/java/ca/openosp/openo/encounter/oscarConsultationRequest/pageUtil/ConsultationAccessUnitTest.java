package ca.openosp.openo.encounter.oscarConsultationRequest.pageUtil;

import ca.openosp.openo.commn.dao.ConsultationRequestDao;
import ca.openosp.openo.commn.model.ConsultationRequest;
import ca.openosp.openo.managers.SecurityInfoManager;
import ca.openosp.openo.test.unit.OpenOUnitTestBase;
import ca.openosp.openo.utility.LoggedInInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link ConsultationAccess}, the patient and ownership checks used by the consultation request
 * and fax actions.
 *
 * @since 2026-12-27
 */
@DisplayName("ConsultationAccess")
@Tag("unit")
@Tag("security")
class ConsultationAccessUnitTest extends OpenOUnitTestBase {

    private SecurityInfoManager securityInfoManager;
    private ConsultationRequestDao consultationRequestDao;
    private final LoggedInInfo user = mock(LoggedInInfo.class);

    @BeforeEach
    void setUp() {
        securityInfoManager = createAndRegisterMock(SecurityInfoManager.class);
        consultationRequestDao = createAndRegisterMock(ConsultationRequestDao.class);
    }

    private void allowPatient(int demographicNo) {
        String patient = String.valueOf(demographicNo);
        when(securityInfoManager.hasPrivilege(eq(user), eq("_demographic"), eq("r"), eq(patient))).thenReturn(true);
        when(securityInfoManager.isAllowedAccessToPatientRecord(user, demographicNo)).thenReturn(true);
        when(securityInfoManager.hasPrivilege(eq(user), eq("_con"), anyString(), eq(patient))).thenReturn(true);
    }

    private void storeConsultation(int id, int demographicNo) {
        ConsultationRequest consultation = new ConsultationRequest();
        consultation.setDemographicId(demographicNo);
        when(consultationRequestDao.find(id)).thenReturn(consultation);
    }

    @Nested
    @DisplayName("requirePatient")
    class RequirePatient {

        @Test
        void shouldReturnPatientNumber_whenUserMayAccessPatient() {
            allowPatient(42);
            assertThat(ConsultationAccess.requirePatient(user, "42", "w")).isEqualTo(42);
        }

        @Test
        void shouldThrowSecurityException_whenPatientIsLockedForUser() {
            allowPatient(42);
            when(securityInfoManager.isAllowedAccessToPatientRecord(user, 42)).thenReturn(false);
            assertThatThrownBy(() -> ConsultationAccess.requirePatient(user, "42", "w"))
                    .isInstanceOf(SecurityException.class);
        }

        @Test
        void shouldThrowSecurityException_whenUserLacksConsultationRight() {
            allowPatient(42);
            when(securityInfoManager.hasPrivilege(eq(user), eq("_con"), eq("w"), eq("42"))).thenReturn(false);
            assertThatThrownBy(() -> ConsultationAccess.requirePatient(user, "42", "w"))
                    .isInstanceOf(SecurityException.class);
        }

        @Test
        void shouldThrowSecurityException_whenPatientNumberIsBlankOrInvalid() {
            assertThatThrownBy(() -> ConsultationAccess.requirePatient(user, "", "r")).isInstanceOf(SecurityException.class);
            assertThatThrownBy(() -> ConsultationAccess.requirePatient(user, "1 OR 1=1", "r")).isInstanceOf(SecurityException.class);
        }
    }

    @Nested
    @DisplayName("requireConsultationOf")
    class RequireConsultationOf {

        @Test
        void shouldReturnConsultation_whenItBelongsToPatient() {
            storeConsultation(7, 42);
            assertThat(ConsultationAccess.requireConsultationOf("7", 42).getDemographicId()).isEqualTo(42);
        }

        @Test
        void shouldThrowSecurityException_whenConsultationBelongsToAnotherPatient() {
            storeConsultation(7, 99);
            assertThatThrownBy(() -> ConsultationAccess.requireConsultationOf("7", 42))
                    .isInstanceOf(SecurityException.class);
        }

        @Test
        void shouldThrowSecurityException_whenConsultationDoesNotExist() {
            when(consultationRequestDao.find(any(Integer.class))).thenReturn(null);
            assertThatThrownBy(() -> ConsultationAccess.requireConsultationOf("7", 42))
                    .isInstanceOf(SecurityException.class);
        }

        @Test
        void shouldThrowSecurityException_whenRequestIdIsNotANumber() {
            assertThatThrownBy(() -> ConsultationAccess.requireConsultationOf("abc", 42))
                    .isInstanceOf(SecurityException.class);
            assertThatThrownBy(() -> ConsultationAccess.requireConsultationOf(null, 42))
                    .isInstanceOf(SecurityException.class);
        }
    }
}
