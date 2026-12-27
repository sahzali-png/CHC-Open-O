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
        limiter.tryAcquire(7);
        limiter.tryAcquire(7);
        assertThat(limiter.isLocked(7)).isFalse();
        limiter.tryAcquire(7);
        assertThat(limiter.isLocked(7)).isTrue();
    }

    @Test
    void shouldKeepAccountsSeparate_whenOneIsLocked() {
        for (int i = 0; i < 3; i++) {
            limiter.tryAcquire(7);
        }
        assertThat(limiter.isLocked(8)).isFalse();
    }

    @Test
    void shouldUnlock_whenLockPeriodHasPassedSinceLastWrongCode() {
        for (int i = 0; i < 3; i++) {
            limiter.tryAcquire(7);
        }
        clock.advance(Duration.ofMinutes(14));
        assertThat(limiter.isLocked(7)).isTrue();
        clock.advance(Duration.ofMinutes(2));
        assertThat(limiter.isLocked(7)).isFalse();
    }

    @Test
    void shouldStartCountAfresh_whenEarlierWrongCodesHaveExpired() {
        limiter.tryAcquire(7);
        limiter.tryAcquire(7);
        clock.advance(Duration.ofMinutes(16));
        limiter.tryAcquire(7);
        assertThat(limiter.isLocked(7)).isFalse();
    }

    @Test
    void shouldRefuseAttempt_whenMaxAttemptsAlreadyReserved() {
        assertThat(limiter.tryAcquire(7)).isTrue();
        assertThat(limiter.tryAcquire(7)).isTrue();
        assertThat(limiter.tryAcquire(7)).isTrue();
        assertThat(limiter.tryAcquire(7)).isFalse();
    }

    @Test
    void shouldAllowAtMostMaxAttempts_whenRequestsArriveConcurrently() throws Exception {
        MfaAttemptLimiter wide = new MfaAttemptLimiter(clock, 10, Duration.ofMinutes(15));
        java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newFixedThreadPool(16);
        java.util.concurrent.CountDownLatch start = new java.util.concurrent.CountDownLatch(1);
        java.util.concurrent.atomic.AtomicInteger allowed = new java.util.concurrent.atomic.AtomicInteger();
        java.util.List<java.util.concurrent.Future<?>> futures = new java.util.ArrayList<>();
        for (int i = 0; i < 200; i++) {
            futures.add(pool.submit(() -> {
                start.await();
                if (wide.tryAcquire(7)) {
                    allowed.incrementAndGet();
                }
                return null;
            }));
        }
        start.countDown();
        for (java.util.concurrent.Future<?> f : futures) {
            f.get();
        }
        pool.shutdown();
        assertThat(allowed.get()).isEqualTo(10);
    }

    @Test
    void shouldClearCount_whenCorrectCodeIsEntered() {
        limiter.tryAcquire(7);
        limiter.tryAcquire(7);
        limiter.recordSuccess(7);
        limiter.tryAcquire(7);
        assertThat(limiter.isLocked(7)).isFalse();
    }
}
