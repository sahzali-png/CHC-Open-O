package ca.openosp.openo.test.security;

import ca.openosp.openo.casemgmt.service.CaseManagementManager;
import ca.openosp.openo.encounter.oscarConsultationRequest.pageUtil.ConsultationClinicalData2Action;
import ca.openosp.openo.managers.AllergyManager;
import ca.openosp.openo.managers.PrescriptionManager;
import ca.openosp.openo.managers.SecurityInfoManager;
import ca.openosp.openo.test.base.OpenOWebTestBase;
import ca.openosp.openo.utility.LoggedInInfo;
import ca.openosp.openo.utility.PatientAccessGuard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Tests the patient-level checks that stop a user from reading or changing a patient the clinic has locked
 * away from them by editing the patient number in a request.
 *
 * @since 2026-12-25
 */
@DisplayName("Patient-level access checks")
@Tag("web")
@Tag("security")
class PatientAccessGuardTest extends OpenOWebTestBase {

    private PrescriptionManager prescriptionManager;

    @BeforeEach
    void setUp() {
        replaceSpringUtilsBean(SecurityInfoManager.class, mockSecurityInfoManager);
        prescriptionManager = mock(PrescriptionManager.class);
        replaceSpringUtilsBean(PrescriptionManager.class, prescriptionManager);
        replaceSpringUtilsBean(AllergyManager.class, mock(AllergyManager.class));
        replaceSpringUtilsBean(CaseManagementManager.class, mock(CaseManagementManager.class));
        setSessionAttribute(LoggedInInfo.class.getName() + ".LOGGED_IN_INFO_KEY", mockLoggedInInfo);
        when(mockSecurityInfoManager.hasPrivilege(any(), anyString(), anyString(), any())).thenReturn(true);
        when(mockSecurityInfoManager.isAllowedAccessToPatientRecord(any(), any())).thenReturn(true);
    }

    @Nested
    @DisplayName("parsing a patient number")
    class Parsing {

        @Test
        @DisplayName("should return null when the parameter is missing or blank")
        void shouldReturnNull_whenValueMissing() {
            assertThat(PatientAccessGuard.parseDemographicNo(null)).isNull();
            assertThat(PatientAccessGuard.parseDemographicNo("  ")).isNull();
        }

        @Test
        @DisplayName("should parse a positive whole number")
        void shouldParseNumber_whenValueValid() {
            assertThat(PatientAccessGuard.parseDemographicNo(" 42 ")).isEqualTo(42);
        }

        @Test
        @DisplayName("should reject text and non-positive numbers")
        void shouldThrowSecurityException_whenValueInvalid() {
            assertThatThrownBy(() -> PatientAccessGuard.parseDemographicNo("42 OR 1=1"))
                    .isInstanceOf(SecurityException.class);
            assertThatThrownBy(() -> PatientAccessGuard.parseDemographicNo("-3"))
                    .isInstanceOf(SecurityException.class);
        }
    }

    @Nested
    @DisplayName("requiring access to a patient")
    class RequireAccess {

        @Test
        @DisplayName("should allow access when the user may see the patient")
        void shouldAllow_whenUserMaySeePatient() {
            assertThatCode(() -> PatientAccessGuard.requirePatientAccess(mockLoggedInInfo, 42, "_con", "r"))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("should refuse when no patient number is given")
        void shouldThrowSecurityException_whenPatientMissing() {
            assertThatThrownBy(() -> PatientAccessGuard.requirePatientAccess(mockLoggedInInfo, null))
                    .isInstanceOf(SecurityException.class);
        }

        @Test
        @DisplayName("should refuse when the patient record is locked for this user")
        void shouldThrowSecurityException_whenPatientLocked() {
            when(mockSecurityInfoManager.isAllowedAccessToPatientRecord(any(), eq(42))).thenReturn(false);

            assertThatThrownBy(() -> PatientAccessGuard.requirePatientAccess(mockLoggedInInfo, 42))
                    .isInstanceOf(SecurityException.class);
        }

        @Test
        @DisplayName("should refuse when the user lacks the extra object for this patient")
        void shouldThrowSecurityException_whenObjectDeniedForPatient() {
            when(mockSecurityInfoManager.hasPrivilege(any(), eq("_billing"), eq("r"), eq("42"))).thenReturn(false);

            assertThatThrownBy(() -> PatientAccessGuard.requirePatientAccess(mockLoggedInInfo, 42, "_billing", "r"))
                    .isInstanceOf(SecurityException.class);
        }
    }

    @Nested
    @DisplayName("consultation clinical data")
    class ConsultationClinicalData {

        @Test
        @DisplayName("should not return medications for a patient locked away from the user")
        void shouldThrowSecurityException_whenPatientLocked() {
            addRequestParameter("demographicNo", "42");
            when(mockSecurityInfoManager.isAllowedAccessToPatientRecord(any(), eq(42))).thenReturn(false);

            assertThatThrownBy(() -> new ConsultationClinicalData2Action().execute())
                    .isInstanceOf(SecurityException.class)
                    .hasMessageContaining("patient access denied");
            verifyNoInteractions(prescriptionManager);
        }

        @Test
        @DisplayName("should refuse a request with no patient number")
        void shouldThrowSecurityException_whenPatientMissing() {
            assertThatThrownBy(() -> new ConsultationClinicalData2Action().execute())
                    .isInstanceOf(SecurityException.class);
            verifyNoInteractions(prescriptionManager);
        }
    }
}
