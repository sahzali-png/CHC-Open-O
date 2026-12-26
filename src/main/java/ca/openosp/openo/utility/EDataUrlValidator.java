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
package ca.openosp.openo.utility;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

import ca.openosp.OscarProperties;

/**
 * Checks the specialist "eData" URL, the address to which OpenO EMR posts consultation requests, lab results and
 * documents as encrypted HL7 (see {@code ca.openosp.openo.commn.hl7.v2.oscar_to_oscar.SendingUtils}).
 *
 * <p>Because the server itself makes the connection, an unchecked URL lets whoever can edit a specialist send
 * patient data to any host, including services on the clinic's own network (server-side request forgery). A URL
 * is accepted only when:</p>
 * <ul>
 *   <li>it is an absolute {@code https} URL with a host name and no user name or password in it;</li>
 *   <li>its host is listed, exactly (case ignored), in the {@value #ALLOWED_HOSTS_PROPERTY} setting of
 *       {@code oscar.properties}, a comma-separated list. When the setting is empty, no host is allowed;</li>
 *   <li>every address the host resolves to is a public address: loopback, private (site-local), link-local,
 *       carrier-grade NAT, unique-local IPv6, multicast, the unspecified address and other reserved ranges are
 *       refused. {@link #resolvePublicAddresses(String)} applies this on every connection, so a host whose DNS
 *       later changes to a private address is refused at that point.</li>
 * </ul>
 *
 * @since 2026-12-26
 */
public final class EDataUrlValidator {

    /**
     * The {@code oscar.properties} key holding the comma-separated host names that may receive eData.
     */
    public static final String ALLOWED_HOSTS_PROPERTY = "consultation.edata.allowed_hosts";

    private EDataUrlValidator() {
    }

    /**
     * Checks a URL before it is stored on a specialist: scheme, form and host allowlist, and, when the host is
     * an IP address literal, that the address is public. Host names are not resolved here; that happens on each
     * connection through {@link #resolvePublicAddresses(String)}.
     *
     * @param url String the URL to check
     * @return URI the parsed URL
     * @throws SecurityException if the URL is not acceptable
     */
    public static URI validateForStorage(String url) {
        return validateForStorage(url, getAllowedHosts());
    }

    /**
     * Checks a URL against a given host allowlist, without DNS resolution. See {@link #validateForStorage(String)}.
     *
     * @param url String the URL to check
     * @param allowedHosts Set&lt;String&gt; the allowed host names, lower case
     * @return URI the parsed URL
     * @throws SecurityException if the URL is not acceptable
     */
    public static URI validateForStorage(String url, Set<String> allowedHosts) {
        if (url == null || url.trim().isEmpty()) {
            throw new SecurityException("eData URL is empty");
        }
        URI uri;
        try {
            uri = new URI(url.trim());
        } catch (URISyntaxException e) {
            throw new SecurityException("eData URL is not a valid URL");
        }
        if (!uri.isAbsolute() || !"https".equalsIgnoreCase(uri.getScheme())) {
            throw new SecurityException("eData URL must use https");
        }
        if (uri.getRawUserInfo() != null) {
            throw new SecurityException("eData URL must not contain a user name or password");
        }
        String host = normalizeHost(uri.getHost());
        if (host == null) {
            throw new SecurityException("eData URL has no host");
        }
        if (allowedHosts == null || !allowedHosts.contains(host)) {
            throw new SecurityException("eData URL host is not on the allowed list (" + ALLOWED_HOSTS_PROPERTY + ")");
        }
        if (isIpLiteral(host)) {
            InetAddress address;
            try {
                address = InetAddress.getByName(host);
            } catch (UnknownHostException e) {
                throw new SecurityException("eData URL host is not a valid address");
            }
            if (isBlockedAddress(address)) {
                throw new SecurityException("eData URL points to a private or reserved address");
            }
        }
        return uri;
    }

    /**
     * Checks a URL immediately before a connection is made: everything {@link #validateForStorage(String)} checks,
     * plus resolution of the host, every address of which must be public.
     *
     * @param url String the URL to check
     * @return URI the parsed URL
     * @throws SecurityException if the URL is not acceptable or its host does not resolve to public addresses only
     */
    public static URI validateForSending(String url) {
        URI uri = validateForStorage(url);
        try {
            resolvePublicAddresses(uri.getHost());
        } catch (UnknownHostException e) {
            throw new SecurityException("eData URL host cannot be resolved");
        }
        return uri;
    }

    /**
     * Resolves a host and returns its addresses only when all of them are public. Intended for use as the DNS
     * resolver of the HTTP client that posts eData, so the address actually connected to is the one checked.
     *
     * @param host String the host name or address literal
     * @return InetAddress[] the host's addresses, all public
     * @throws UnknownHostException if the host cannot be resolved
     * @throws SecurityException if the host is not on the allowlist or any address is private or reserved
     */
    public static InetAddress[] resolvePublicAddresses(String host) throws UnknownHostException {
        String normalized = normalizeHost(host);
        if (normalized == null || !getAllowedHosts().contains(normalized)) {
            throw new SecurityException("eData host is not on the allowed list (" + ALLOWED_HOSTS_PROPERTY + ")");
        }
        InetAddress[] addresses = InetAddress.getAllByName(normalized);
        if (addresses == null || addresses.length == 0) {
            throw new UnknownHostException("no address for eData host");
        }
        for (InetAddress address : addresses) {
            if (isBlockedAddress(address)) {
                throw new SecurityException("eData host resolves to a private or reserved address");
            }
        }
        return addresses;
    }

    /**
     * Tells whether an address is one the server must not post eData to: unspecified, loopback, link-local,
     * private (site-local), multicast, carrier-grade NAT (100.64.0.0/10), "this network" (0.0.0.0/8), IETF
     * protocol assignments (192.0.0.0/24), benchmarking (198.18.0.0/15), reserved (240.0.0.0/4, including the
     * broadcast address), IPv6 unique-local (fc00::/7), and IPv6 addresses that embed one of those IPv4 addresses
     * (IPv4-compatible, IPv4-mapped and NAT64 64:ff9b::/96).
     *
     * @param address InetAddress the address to check
     * @return boolean true if the address is blocked
     */
    public static boolean isBlockedAddress(InetAddress address) {
        if (address == null) {
            return true;
        }
        if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress()
                || address.isSiteLocalAddress() || address.isMulticastAddress()) {
            return true;
        }
        byte[] b = address.getAddress();
        if (address instanceof Inet4Address) {
            return isBlockedIpv4(b);
        }
        if (address instanceof Inet6Address && b.length == 16) {
            // fc00::/7 unique local
            if ((b[0] & 0xFE) == 0xFC) {
                return true;
            }
            // IPv4-compatible (::a.b.c.d), IPv4-mapped (::ffff:a.b.c.d) and NAT64 (64:ff9b::a.b.c.d)
            boolean firstTenZero = true;
            for (int i = 0; i < 10; i++) {
                if (b[i] != 0) {
                    firstTenZero = false;
                    break;
                }
            }
            boolean compatibleOrMapped = firstTenZero
                    && ((b[10] == 0 && b[11] == 0) || ((b[10] & 0xFF) == 0xFF && (b[11] & 0xFF) == 0xFF));
            boolean nat64 = (b[0] & 0xFF) == 0x00 && (b[1] & 0xFF) == 0x64 && (b[2] & 0xFF) == 0xFF
                    && (b[3] & 0xFF) == 0x9B;
            for (int i = 4; nat64 && i < 12; i++) {
                if (b[i] != 0) {
                    nat64 = false;
                }
            }
            if (compatibleOrMapped || nat64) {
                byte[] v4 = new byte[]{b[12], b[13], b[14], b[15]};
                try {
                    InetAddress embedded = InetAddress.getByAddress(v4);
                    return embedded.isAnyLocalAddress() || embedded.isLoopbackAddress()
                            || embedded.isLinkLocalAddress() || embedded.isSiteLocalAddress()
                            || embedded.isMulticastAddress() || isBlockedIpv4(v4);
                } catch (UnknownHostException e) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isBlockedIpv4(byte[] b) {
        int b0 = b[0] & 0xFF;
        int b1 = b[1] & 0xFF;
        int b2 = b[2] & 0xFF;
        return b0 == 0
                || b0 == 10
                || b0 == 127
                || (b0 == 100 && b1 >= 64 && b1 <= 127)
                || (b0 == 169 && b1 == 254)
                || (b0 == 172 && b1 >= 16 && b1 <= 31)
                || (b0 == 192 && b1 == 0 && b2 == 0)
                || (b0 == 192 && b1 == 168)
                || (b0 == 198 && (b1 == 18 || b1 == 19))
                || b0 >= 224;
    }

    /**
     * Reads the allowed host names from {@code oscar.properties}.
     *
     * @return Set&lt;String&gt; the allowed host names in lower case; empty when the setting is missing or blank
     */
    public static Set<String> getAllowedHosts() {
        String value = OscarProperties.getInstance().getProperty(ALLOWED_HOSTS_PROPERTY, "");
        return parseAllowedHosts(value);
    }

    /**
     * Parses a comma-separated list of host names.
     *
     * @param value String the comma-separated host names, may be null
     * @return Set&lt;String&gt; the host names in lower case, without blanks
     */
    public static Set<String> parseAllowedHosts(String value) {
        if (value == null || value.trim().isEmpty()) {
            return Collections.emptySet();
        }
        Set<String> hosts = new LinkedHashSet<>();
        for (String part : value.split(",")) {
            String host = normalizeHost(part);
            if (host != null) {
                hosts.add(host);
            }
        }
        return Collections.unmodifiableSet(hosts);
    }

    private static String normalizeHost(String host) {
        if (host == null) {
            return null;
        }
        String h = host.trim().toLowerCase(Locale.ROOT);
        if (h.startsWith("[") && h.endsWith("]")) {
            h = h.substring(1, h.length() - 1);
        }
        while (h.endsWith(".")) {
            h = h.substring(0, h.length() - 1);
        }
        return h.isEmpty() ? null : h;
    }

    private static boolean isIpLiteral(String host) {
        return host.contains(":") || host.matches("[0-9.]+");
    }
}
