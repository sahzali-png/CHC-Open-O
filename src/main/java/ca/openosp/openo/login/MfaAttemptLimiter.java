package ca.openosp.openo.login;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import ca.openosp.OscarProperties;

/**
 * Counts wrong MFA codes per account, across sessions and client addresses, so that the six-digit code cannot be
 * guessed by repeating the password step (which starts a new session) or by spreading guesses over many addresses.
 *
 * <p>After {@code mfa_max_failed_codes} wrong codes (default 10) within {@code mfa_lock_minutes} (default 15), MFA
 * sign-in for that account is refused until that many minutes have passed since the last wrong code. A correct
 * code clears the count. Counts are kept in this server's memory: they are lost on restart and are not shared
 * between servers behind a load balancer.</p>
 *
 * @since 2026-12-27
 */
public final class MfaAttemptLimiter {

    private static final MfaAttemptLimiter INSTANCE = new MfaAttemptLimiter(Clock.systemUTC(),
            intProperty("mfa_max_failed_codes", 10), Duration.ofMinutes(intProperty("mfa_lock_minutes", 15)));

    private final Clock clock;
    private final int maxFailures;
    private final Duration window;
    private final Map<Integer, Failures> failuresByAccount = new ConcurrentHashMap<>();

    private record Failures(int count, Instant last) {
    }

    MfaAttemptLimiter(Clock clock, int maxFailures, Duration window) {
        this.clock = clock;
        this.maxFailures = maxFailures;
        this.window = window;
    }

    /**
     * Returns the shared limiter used by sign-in.
     *
     * @return MfaAttemptLimiter the application-wide instance
     */
    public static MfaAttemptLimiter getInstance() {
        return INSTANCE;
    }

    /**
     * Whether MFA sign-in is currently refused for the account because of too many wrong codes.
     *
     * @param securityId Integer the account's security record id
     * @return boolean true if the account is locked out of MFA sign-in
     */
    public boolean isLocked(Integer securityId) {
        Failures f = current(securityId);
        return f != null && f.count() >= maxFailures;
    }

    /**
     * Reserves one code attempt for the account before the code is checked, counting it as a wrong code until
     * {@link #recordSuccess} clears the count. The check and the count happen in one atomic step, so requests
     * sent at the same time cannot all pass the limit before any of them is counted.
     *
     * @param securityId Integer the account's security record id
     * @return boolean true if the attempt may go ahead; false if the account has used up its attempts
     */
    public boolean tryAcquire(Integer securityId) {
        Instant now = clock.instant();
        boolean[] allowed = new boolean[1];
        failuresByAccount.compute(securityId, (id, f) -> {
            if (f == null || expired(f, now)) {
                allowed[0] = true;
                return new Failures(1, now);
            }
            if (f.count() >= maxFailures) {
                allowed[0] = false;
                return f;
            }
            allowed[0] = true;
            return new Failures(f.count() + 1, now);
        });
        return allowed[0];
    }

    /**
     * Clears the count after a correct code (including the attempt reserved for it).
     *
     * @param securityId Integer the account's security record id
     */
    public void recordSuccess(Integer securityId) {
        failuresByAccount.remove(securityId);
    }

    private Failures current(Integer securityId) {
        Failures f = failuresByAccount.get(securityId);
        if (f != null && expired(f, clock.instant())) {
            failuresByAccount.remove(securityId, f);
            return null;
        }
        return f;
    }

    private boolean expired(Failures f, Instant now) {
        return f.last().plus(window).isBefore(now);
    }

    private static int intProperty(String key, int fallback) {
        try {
            int value = Integer.parseInt(OscarProperties.getInstance().getProperty(key, String.valueOf(fallback)).trim());
            return value > 0 ? value : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
