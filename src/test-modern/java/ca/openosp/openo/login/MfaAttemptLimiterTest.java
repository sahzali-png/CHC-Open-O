package ca.openosp.openo.login;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for {@link MfaAttemptLimiter}, the per-account limit on wrong MFA codes.
 *
 * @since 2026-12-27
 */
@DisplayName("MfaAttemptLimiter")
@Tag("unit")
@Tag("security")
class MfaAttemptLimiterTest {

    /** A clock the test moves by hand. */
    private static final class MovableClock extends Clock {
        private Instant now = Instant.parse("2026-12-27T00:00:00Z");

        void advance(Duration d) {
            now = now.plus(d);
        }

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    private final MovableClock clock = new MovableClock();
    private final MfaAttemptLimiter limiter = new MfaAttemptLimiter(clock, 3, Duration.ofMinutes(15));

    @Test
    void shouldLockAccount_whenMaxWrongCodesReached() {
        limiter.recordFailure(7);
        limiter.recordFailure(7);
        assertThat(limiter.isLocked(7)).isFalse();
        limiter.recordFailure(7);
        assertThat(limiter.isLocked(7)).isTrue();
    }

    @Test
    void shouldKeepAccountsSeparate_whenOneIsLocked() {
        for (int i = 0; i < 3; i++) {
            limiter.recordFailure(7);
        }
        assertThat(limiter.isLocked(8)).isFalse();
    }

    @Test
    void shouldUnlock_whenLockPeriodHasPassedSinceLastWrongCode() {
        for (int i = 0; i < 3; i++) {
            limiter.recordFailure(7);
        }
        clock.advance(Duration.ofMinutes(14));
        assertThat(limiter.isLocked(7)).isTrue();
        clock.advance(Duration.ofMinutes(2));
        assertThat(limiter.isLocked(7)).isFalse();
    }

    @Test
    void shouldStartCountAfresh_whenEarlierWrongCodesHaveExpired() {
        limiter.recordFailure(7);
        limiter.recordFailure(7);
        clock.advance(Duration.ofMinutes(16));
        limiter.recordFailure(7);
        assertThat(limiter.isLocked(7)).isFalse();
    }

    @Test
    void shouldClearCount_whenCorrectCodeIsEntered() {
        limiter.recordFailure(7);
        limiter.recordFailure(7);
        limiter.recordSuccess(7);
        limiter.recordFailure(7);
        assertThat(limiter.isLocked(7)).isFalse();
    }
}
