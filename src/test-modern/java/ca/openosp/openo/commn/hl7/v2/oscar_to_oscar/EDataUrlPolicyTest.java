package ca.openosp.openo.commn.hl7.v2.oscar_to_oscar;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Collections;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for {@link EDataUrlPolicy}, the checks on a specialist's eData URL before consultation data is
 * saved against it or sent to it. DNS is replaced by a fixed resolver, so no lookups are made.
 *
 * @since 2026-12-27
 */
@DisplayName("EDataUrlPolicy")
@Tag("unit")
@Tag("fast")
@Tag("security")
class EDataUrlPolicyTest {

    private static final Set<String> NO_LIST = Collections.emptySet();

    private static EDataUrlPolicy.Resolver resolvesTo(String ip) {
        return host -> new InetAddress[]{InetAddress.getByName(ip)};
    }

    @Nested
    @DisplayName("on save")
    class OnSave {

        @Test
        void shouldAllowBlankUrl_whenSpecialistHasNoEData() {
            assertThatCode(() -> EDataUrlPolicy.validateForSave("  ", NO_LIST)).doesNotThrowAnyException();
        }

        @Test
        void shouldAllowHttpsUrl_whenNoAllowlistIsSet() {
            assertThatCode(() -> EDataUrlPolicy.validateForSave("https://emr.example.org/oscar/lab/upload", NO_LIST))
                    .doesNotThrowAnyException();
        }

        @Test
        void shouldRejectHttpUrl_whenSaving() {
            assertThatThrownBy(() -> EDataUrlPolicy.validateForSave("http://emr.example.org/upload", NO_LIST))
                    .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("https");
        }

        @Test
        void shouldRejectOtherSchemes_whenSaving() {
            assertThatThrownBy(() -> EDataUrlPolicy.validateForSave("file:///etc/passwd", NO_LIST))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void shouldRejectUserInfo_whenSaving() {
            assertThatThrownBy(() -> EDataUrlPolicy.validateForSave("https://user:pw@emr.example.org/u", NO_LIST))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void shouldRejectUnlistedHost_whenAllowlistIsSet() {
            assertThatThrownBy(() -> EDataUrlPolicy.validateForSave("https://evil.example.com/u", Set.of("emr.example.org")))
                    .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("allowed_hosts");
        }

        @Test
        void shouldAllowListedHostInAnyCase_whenAllowlistIsSet() {
            assertThatCode(() -> EDataUrlPolicy.validateForSave("https://EMR.Example.org/u", Set.of("emr.example.org")))
                    .doesNotThrowAnyException();
        }
    }

    @Nested
    @DisplayName("before send")
    class BeforeSend {

        @Test
        void shouldAllowPublicAddress_whenNoAllowlistIsSet() {
            assertThatCode(() -> EDataUrlPolicy.validateBeforeSend("https://emr.example.org/u", NO_LIST, resolvesTo("203.0.113.10")))
                    .doesNotThrowAnyException();
        }

        @Test
        void shouldRejectLoopback_whenHostIsNotListed() {
            assertThatThrownBy(() -> EDataUrlPolicy.validateBeforeSend("https://emr.example.org/u", NO_LIST, resolvesTo("127.0.0.1")))
                    .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("internal");
        }

        @Test
        void shouldRejectPrivateAddress_whenHostIsNotListed() {
            assertThatThrownBy(() -> EDataUrlPolicy.validateBeforeSend("https://emr.example.org/u", NO_LIST, resolvesTo("10.1.2.3")))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void shouldRejectIpv6UniqueLocal_whenHostIsNotListed() {
            assertThatThrownBy(() -> EDataUrlPolicy.validateBeforeSend("https://emr.example.org/u", NO_LIST, resolvesTo("fd00::1")))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void shouldAllowPrivateAddress_whenHostIsListed() {
            assertThatCode(() -> EDataUrlPolicy.validateBeforeSend("https://emr.internal/u", Set.of("emr.internal"), resolvesTo("10.1.2.3")))
                    .doesNotThrowAnyException();
        }

        @Test
        void shouldRejectMetadataAddress_evenWhenHostIsListed() {
            assertThatThrownBy(() -> EDataUrlPolicy.validateBeforeSend("https://emr.internal/u", Set.of("emr.internal"), resolvesTo("169.254.169.254")))
                    .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("link-local");
        }

        @ParameterizedTest
        @ValueSource(strings = {"100.64.0.1", "0.1.2.3", "192.0.0.8", "198.18.0.1", "240.0.0.1", "::ffff:10.0.0.1",
                "2002:0a00:0001::1", "64:ff9b::0a00:0001", "::10.0.0.1"})
        void shouldRejectReservedOrEmbeddedInternalAddress_whenHostIsNotListed(String ip) {
            assertThatThrownBy(() -> EDataUrlPolicy.validateBeforeSend("https://emr.example.org/u", NO_LIST, resolvesTo(ip)))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @ParameterizedTest
        @ValueSource(strings = {"64:ff9b::a9fe:a9fe", "2002:a9fe:a9fe::1", "::ffff:169.254.169.254"})
        void shouldRejectMetadataAddressInIpv6Form_evenWhenHostIsListed(String ip) {
            assertThatThrownBy(() -> EDataUrlPolicy.validateBeforeSend("https://emr.internal/u", Set.of("emr.internal"), resolvesTo(ip)))
                    .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("link-local");
        }

        @ParameterizedTest
        @ValueSource(strings = {"2606:4700::1111", "2002:cb00:710a::1", "8.8.8.8"})
        void shouldAllowPublicAddress_whenNotInternalInAnyForm(String ip) {
            assertThatCode(() -> EDataUrlPolicy.validateBeforeSend("https://emr.example.org/u", NO_LIST, resolvesTo(ip)))
                    .doesNotThrowAnyException();
        }

        @Test
        void shouldAllowIpv6Loopback_whenHostIsListed() {
            assertThatCode(() -> EDataUrlPolicy.validateBeforeSend("https://emr.internal/u", Set.of("emr.internal"), resolvesTo("::1")))
                    .doesNotThrowAnyException();
        }

        @Test
        void shouldRejectBlankUrl_whenSending() {
            assertThatThrownBy(() -> EDataUrlPolicy.validateBeforeSend("", NO_LIST, resolvesTo("203.0.113.10")))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void shouldRejectUnresolvableHost_whenSending() {
            EDataUrlPolicy.Resolver fails = host -> {
                throw new UnknownHostException(host);
            };
            assertThatThrownBy(() -> EDataUrlPolicy.validateBeforeSend("https://emr.example.org/u", NO_LIST, fails))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }
}
