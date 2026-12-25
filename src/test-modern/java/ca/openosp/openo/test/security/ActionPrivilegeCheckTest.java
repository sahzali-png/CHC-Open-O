package ca.openosp.openo.test.security;

import ca.openosp.openo.managers.SecurityInfoManager;
import ca.openosp.openo.providers.pageUtil.ProEditColour2Action;
import ca.openosp.openo.report.pageUtil.RptFluBilling2Action;
import ca.openosp.openo.test.base.OpenOWebTestBase;
import ca.openosp.openo.util.OscarStatus2Action;
import ca.openosp.openo.utility.LoggedInInfo;
import ca.openosp.openo.waitinglist.pageUtil.WLEditWaitingListName2Action;
import org.apache.struts2.ActionSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Spot-checks the permission checks added to Struts actions in the December 2026 security review:
 * each action must ask for its security object and refuse to run without it.
 *
 * @since 2026-12-25
 */
@DisplayName("Struts action permission checks")
@Tag("web")
@Tag("security")
class ActionPrivilegeCheckTest extends OpenOWebTestBase {

    @BeforeEach
    void setUp() {
        replaceSpringUtilsBean(SecurityInfoManager.class, mockSecurityInfoManager);
        setSessionAttribute(LoggedInInfo.class.getName() + ".LOGGED_IN_INFO_KEY", mockLoggedInInfo);
        when(mockSecurityInfoManager.hasPrivilege(any(), anyString(), anyString(), any())).thenReturn(false);
    }

    @Test
    @DisplayName("should refuse to change the provider colour when the _pref privilege is missing")
    void shouldThrowSecurityException_whenPrefPrivilegeMissing() {
        assertDenied(ProEditColour2Action::new, "_pref", "w");
    }

    @Test
    @DisplayName("should refuse to rename a waiting list when the admin privilege is missing")
    void shouldThrowSecurityException_whenAdminMiscPrivilegeMissing() {
        assertDenied(WLEditWaitingListName2Action::new, "_admin,_admin.misc", "w");
    }

    @Test
    @DisplayName("should refuse to run the flu billing report when the report privilege is missing")
    void shouldThrowSecurityException_whenReportPrivilegeMissing() {
        assertDenied(RptFluBilling2Action::new, "_report,_admin.reporting", "r");
    }

    @Test
    @DisplayName("should refuse to show system status when the admin privilege is missing")
    void shouldThrowSecurityException_whenStatusPrivilegeMissing() {
        assertDenied(OscarStatus2Action::new, "_admin,_admin.misc", "r");
    }

    private void assertDenied(Supplier<? extends ActionSupport> factory, String secObject, String right) {
        ActionSupport action = factory.get();

        assertThatThrownBy(action::execute)
                .isInstanceOf(SecurityException.class)
                .hasMessageContaining(secObject);
        verify(mockSecurityInfoManager).hasPrivilege(any(), eq(secObject), eq(right), isNull());
    }
}
