package ca.openosp.openo.commn.hl7.v2.oscar_to_oscar;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.Collections;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import ca.openosp.OscarProperties;

/**
 * Rules for the eData URL stored on a professional specialist, to which {@link SendingUtils} posts consultation
 * data (HL7, encrypted and signed).
 *
 * <p>The URL is entered in the specialist screen, so without checks it could point the server at an internal
 * address (server-side request forgery) or at any outside host. The rules:</p>
 * <ul>
 *   <li>The URL must be {@code https} with a host and no user name or password in it.</li>
 *   <li>If {@value #ALLOWED_HOSTS_PROPERTY} is set in {@code oscar.properties} (comma-separated host names),
 *       the host must be one of them. Listed hosts may resolve to private or loopback addresses, for clinics
 *       that exchange data over an internal network.</li>
 *   <li>If the property is not set, the host must not resolve to a loopback, private, link-local, unique-local,
 *       wildcard or multicast address.</li>
 *   <li>Link-local, wildcard and multicast addresses (for example the cloud metadata address
 *       {@code 169.254.169.254}) are always refused.</li>
 * </ul>
 *
 * <p>The address check is made just before sending. The HTTP client resolves the name again when it connects,
 * so a host whose DNS answer changes in between is not caught; the allowlist is the stronger control.</p>
 *
 * @since 2026-12-27
 */
public final class EDataUrlPolicy {

    /** {@code oscar.properties} key holding the comma-separated host names eData may be sent to. */
    public static final String ALLOWED_HOSTS_PROPERTY = "consultation.edata.allowed_hosts";

    /** Looks up the addresses of a host name; replaceable in tests. */
    interface Resolver {
        InetAddress[] resolve(String host) throws UnknownHostException;
    }

    private EDataUrlPolicy() {
    }

    /**
     * Checks an eData URL when it is saved on a specialist: scheme, form and allowlist (no DNS lookup).
     *
     * @param url String the URL as entered; blank means no eData and is allowed
     * @throws IllegalArgumentException if the URL breaks the rules
     */
    public static void validateForSave(String url) {
        validateForSave(url, configuredAllowedHosts());
    }

    /**
     * Checks an eData URL just before data is sent to it, including the addresses its host resolves to.
     *
     * @param url String the stored eData URL
     * @throws IllegalArgumentException if the URL is blank or breaks the rules
     */
    public static void validateBeforeSend(String url) {
        validateBeforeSend(url, configuredAllowedHosts(), InetAddress::getAllByName);
    }

    static void validateForSave(String url, Set<String> allowedHosts) {
        if (url == null || url.trim().isEmpty()) {
            return;
        }
        parseAndCheck(url, allowedHosts);
    }

    static void validateBeforeSend(String url, Set<String> allowedHosts, Resolver resolver) {
        if (url == null || url.trim().isEmpty()) {
            throw new IllegalArgumentException("no eData URL is set for this specialist");
        }
        String host = parseAndCheck(url, allowedHosts);
        boolean listed = allowedHosts.contains(host);
        InetAddress[] addresses;
        try {
            addresses = resolver.resolve(host);
        } catch (UnknownHostException e) {
            throw new IllegalArgumentException("eData host cannot be resolved");
        }
        for (InetAddress address : addresses) {
            if (address.isLinkLocalAddress() || address.isAnyLocalAddress() || address.isMulticastAddress()) {
                throw new IllegalArgumentException("eData host resolves to a link-local, wildcard or multicast address");
            }
            if (!listed && isInternal(address)) {
                throw new IllegalArgumentException("eData host resolves to an internal address and is not in "
                        + ALLOWED_HOSTS_PROPERTY);
            }
        }
    }

    /**
     * Parses the URL and applies the checks that need no DNS lookup.
     *
     * @return String the lower-case host name
     */
    private static String parseAndCheck(String url, Set<String> allowedHosts) {
        URI uri;
        try {
            uri = new URI(url.trim());
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("eData URL is not a valid URL");
        }
        if (!"https".equalsIgnoreCase(uri.getScheme())) {
            throw new IllegalArgumentException("eData URL must use https");
        }
        if (uri.getRawUserInfo() != null) {
            throw new IllegalArgumentException("eData URL must not contain a user name or password");
        }
        String host = uri.getHost();
        if (host == null || host.isEmpty()) {
            throw new IllegalArgumentException("eData URL has no host");
        }
        host = host.toLowerCase(Locale.ROOT);
        if (!allowedHosts.isEmpty() && !allowedHosts.contains(host)) {
            throw new IllegalArgumentException("eData host is not in " + ALLOWED_HOSTS_PROPERTY);
        }
        return host;
    }

    private static boolean isInternal(InetAddress address) {
        if (address.isLoopbackAddress() || address.isSiteLocalAddress()) {
            return true;
        }
        // IPv6 unique-local addresses (fc00::/7) are not covered by isSiteLocalAddress()
        return address instanceof Inet6Address && (address.getAddress()[0] & 0xFE) == 0xFC;
    }

    private static Set<String> configuredAllowedHosts() {
        String value = OscarProperties.getInstance().getProperty(ALLOWED_HOSTS_PROPERTY, "");
        if (value.trim().isEmpty()) {
            return Collections.emptySet();
        }
        return Arrays.stream(value.split(","))
                .map(h -> h.trim().toLowerCase(Locale.ROOT))
                .filter(h -> !h.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }
}
