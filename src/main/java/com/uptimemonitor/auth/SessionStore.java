package com.uptimemonitor.auth;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Keeps sessions in memory. After a restart, the admin logs in again. */
public final class SessionStore {

    public static final Duration LIFETIME = Duration.ofHours(12);

    private static final int SECRET_BYTES = 32;

    private final Map<String, Session> sessions = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();
    private final Clock clock;

    public SessionStore(Clock clock) {
        this.clock = clock;
    }

    /** Creates a session with a new ID. */
    public Session create() {
        Instant now = clock.instant();
        sessions.values().removeIf(session -> isExpired(session, now));
        Session session = new Session(newSecret(), newSecret(), now.plus(LIFETIME));
        sessions.put(session.id(), session);
        return session;
    }

    public Optional<Session> find(String id) {
        return Optional.ofNullable(sessions.get(id)).filter(session -> !isExpired(session, clock.instant()));
    }

    public void delete(Session session) {
        sessions.remove(session.id());
    }

    private String newSecret() {
        byte[] secret = new byte[SECRET_BYTES];
        random.nextBytes(secret);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(secret);
    }

    private static boolean isExpired(Session session, Instant now) {
        return !now.isBefore(session.expiresAt());
    }
}
