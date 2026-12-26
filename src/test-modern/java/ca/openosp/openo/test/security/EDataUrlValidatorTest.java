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

import ca.openosp.openo.commn.hl7.v2.oscar_to_oscar.SendingUtils;
import ca.openosp.openo.utility.EDataUrlValidator;
import ca.openosp.openo.utility.LoggedInInfo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.InetAddress;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

/**
 * Tests the checks on the specialist eData URL, to which the server posts consultation data.
 *
 * @since 2026-12-26
 */
@DisplayName("eData URL checks")
@Tag("unit")
@Tag("fast")
@Tag("security")
class EDataUrlValidatorTest {

    private static final Set<String> ALLOWED = Set.of("edata.example.org", "127.0.0.1", "10.1.2.3", "::1");

    @Nested
    @DisplayName("checking a URL before it is stored")
    class Storage {

        @Test
        @DisplayName("should accept an https URL whose host is on the allowed list")
        void shouldAccept_whenHttpsAndHostAllowed() {
            assertThat(EDataUrlValidator.validateForStorage("https://EData.example.org:8443/oscar/lab/newLabUpload.do", ALLOWED)
                    .getHost()).isEqualToIgnoringCase("edata.example.org");
        }

        @ParameterizedTest
        @ValueSource(strings = {
                "http://edata.example.org/upload",
                "ftp://edata.example.org/upload",
                "file:///etc/passwd",
                "//edata.example.org/upload",
                "edata.example.org/upload",
                "https://user:secret@edata.example.org/upload",
                "https:///upload",
                "https://other.example.org/upload",
                "https://edata.example.org.evil.test/upload",
                "not a url",
                " "
        })
        @DisplayName("should refuse a URL that is not https to an allowed host")
        void shouldThrowSecurityException_whenUrlNotAllowed(String url) {
            assertThatThrownBy(() -> EDataUrlValidator.validateForStorage(url, ALLOWED))
                    .isInstanceOf(SecurityException.class);
        }

        @ParameterizedTest
        @ValueSource(strings = {"https://127.0.0.1/upload", "https://10.1.2.3/upload", "https://[::1]/upload"})
        @DisplayName("should refuse a private or loopback address even when it is on the allowed list")
        void shouldThrowSecurityException_whenAllowedHostIsPrivateAddress(String url) {
            assertThatThrownBy(() -> EDataUrlValidator.validateForStorage(url, ALLOWED))
                    .isInstanceOf(SecurityException.class)
                    .hasMessageContaining("private or reserved");
        }

        @Test
        @DisplayName("should refuse every host when the allowed list is empty")
        void shouldThrowSecurityException_whenAllowedListEmpty() {
            assertThatThrownBy(() -> EDataUrlValidator.validateForStorage("https://edata.example.org/", Set.of()))
                    .isInstanceOf(SecurityException.class);
        }
    }

    @Nested
    @DisplayName("classifying addresses")
    class Addresses {

        @ParameterizedTest
        @ValueSource(strings = {
                "0.0.0.0", "127.0.0.1", "127.8.9.10", "10.0.0.1", "172.16.0.1", "172.31.255.255", "192.168.1.1",
                "169.254.169.254", "100.64.0.1", "100.127.255.255", "192.0.0.8", "198.18.0.1", "224.0.0.1",
                "240.0.0.1", "255.255.255.255",
                "::", "::1", "fe80::1", "fc00::1", "fd12:3456::1", "ff02::1",
                "::ffff:127.0.0.1", "::ffff:169.254.169.254", "::10.0.0.1", "64:ff9b::a9fe:a9fe"
        })
        @DisplayName("should block loopback, private, link-local and reserved addresses")
        void shouldBlock_whenAddressNotPublic(String address) throws Exception {
            assertThat(EDataUrlValidator.isBlockedAddress(InetAddress.getByName(address))).isTrue();
        }

        @ParameterizedTest
        @ValueSource(strings = {"8.8.8.8", "142.250.80.46", "172.32.0.1", "100.128.0.1", "2607:f8b0:4005:80b::200e"})
        @DisplayName("should allow public addresses")
        void shouldAllow_whenAddressPublic(String address) throws Exception {
            assertThat(EDataUrlValidator.isBlockedAddress(InetAddress.getByName(address))).isFalse();
        }
    }

    @Nested
    @DisplayName("reading the allowed list")
    class AllowedList {

        @Test
        @DisplayName("should trim, lower-case and drop blanks")
        void shouldNormalizeHosts_whenParsing() {
            assertThat(EDataUrlValidator.parseAllowedHosts(" EData.Example.org , ,other.example.org. "))
                    .containsExactly("edata.example.org", "other.example.org");
        }

        @Test
        @DisplayName("should be empty when the setting is missing")
        void shouldBeEmpty_whenSettingMissing() {
            assertThat(EDataUrlValidator.parseAllowedHosts(null)).isEmpty();
        }
    }

    @Nested
    @DisplayName("sending eData")
    class Sending {

        @Test
        @DisplayName("should refuse to send to a host that is not on the allowed list, before anything is logged")
        void shouldThrowSecurityException_whenSendingToHostNotAllowed() {
            LoggedInInfo loggedInInfo = mock(LoggedInInfo.class);

            assertThatThrownBy(() -> SendingUtils.send(loggedInInfo, "MSH|".getBytes(),
                    "https://169.254.169.254/latest/meta-data/", null, null, "svc"))
                    .isInstanceOf(SecurityException.class);
        }
    }
}
