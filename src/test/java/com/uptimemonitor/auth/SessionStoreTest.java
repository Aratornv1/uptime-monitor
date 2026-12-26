package com.uptimemonitor.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class SessionStoreTest {

    private final TestClock clock = new TestClock();
    private final SessionStore sessions = new SessionStore(clock);

    @Test
    void findsASessionUntilItExpires() {
        Session session = sessions.create();

        clock.advance(SessionStore.LIFETIME.minus(Duration.ofSeconds(1)));
        assertEquals(Optional.of(session), sessions.find(session.id()));

        clock.advance(Duration.ofSeconds(1));
        assertEquals(Optional.empty(), sessions.find(session.id()));
    }

    @Test
    void hidesSecretsInToString() {
        Session session = sessions.create();

        assertFalse(session.toString().contains(session.id()));
        assertFalse(session.toString().contains(session.csrfToken()));
    }

    @Test
    void limitsAttemptsForEachClient() {
        LoginLimiter limiter = new LoginLimiter(clock);
        for (int i = 0; i < LoginLimiter.MAX_ATTEMPTS; i++) {
            assertTrue(limiter.tryAttempt("a"));
        }

        assertFalse(limiter.tryAttempt("a"));
        assertTrue(limiter.tryAttempt("b"));

        clock.advance(LoginLimiter.WINDOW);
        assertTrue(limiter.tryAttempt("a"));
    }
}
