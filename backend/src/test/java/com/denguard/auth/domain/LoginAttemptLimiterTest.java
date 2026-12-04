package com.denguard.auth.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.denguard.support.MutableClock;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Limite de 5 falhas de login por e-mail em 15 min (ADR 0004, T1.02), sem Spring.
 */
class LoginAttemptLimiterTest {

    private static final String ANA = "ana@exemplo.dev";

    private MutableClock clock;
    private LoginAttemptLimiter limiter;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(Instant.parse("2026-12-04T13:00:00Z"));
        limiter = new LoginAttemptLimiter(5, Duration.ofMinutes(15), clock);
    }

    private void fail(String key, int times) {
        for (int i = 0; i < times; i++) {
            limiter.recordFailure(key);
        }
    }

    @Test
    void scn_rf02_5_blocksOnFifthFailure() {
        fail(ANA, 4);
        assertThat(limiter.blockedFor(ANA)).isEmpty();

        fail(ANA, 1);
        assertThat(limiter.blockedFor(ANA)).contains(Duration.ofMinutes(15));
    }

    @Test
    void scn_rf02_5_releasesWhenOldestFailureLeavesWindow() {
        fail(ANA, 1);
        clock.advance(Duration.ofMinutes(5));
        fail(ANA, 4);

        // a falha mais antiga sai da janela 10 min depois
        assertThat(limiter.blockedFor(ANA)).contains(Duration.ofMinutes(10));

        clock.advance(Duration.ofMinutes(10).minusSeconds(1));
        assertThat(limiter.blockedFor(ANA)).contains(Duration.ofSeconds(1));

        clock.advance(Duration.ofSeconds(1));
        assertThat(limiter.blockedFor(ANA)).isEmpty();
    }

    @Test
    void scn_rf02_5_successResetsFailures() {
        fail(ANA, 4);
        limiter.reset(ANA);
        fail(ANA, 4);

        assertThat(limiter.blockedFor(ANA)).isEmpty();
    }

    @Test
    void scn_rf02_5_keysAreIndependent() {
        fail(ANA, 5);

        assertThat(limiter.blockedFor(ANA)).isPresent();
        assertThat(limiter.blockedFor("bia@exemplo.dev")).isEmpty();
    }

    @Test
    void scn_rf02_5_expiredEntriesArePurged() {
        fail(ANA, 2);
        fail("bia@exemplo.dev", 1);
        clock.advance(Duration.ofMinutes(15));
        fail("caio@exemplo.dev", 1);

        limiter.purgeExpired();

        assertThat(limiter.trackedKeys()).isEqualTo(1);
    }
}
