package com.uptimemonitor.auth;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/** Limits how often one client may try to log in. */
public final class LoginLimiter {

    public static final int MAX_ATTEMPTS = 5;
    public static final Duration WINDOW = Duration.ofMinutes(15);

    private record Attempts(int count, Instant end) {
    }

    private final Map<String, Attempts> clients = new HashMap<>();
    private final Clock clock;

    public LoginLimiter(Clock clock) {
        this.clock = clock;
    }

    /** Counts an attempt and returns {@code false} if the client has used all of them. */
    public synchronized boolean tryAttempt(String client) {
        Instant now = clock.instant();
        clients.values().removeIf(attempts -> !now.isBefore(attempts.end()));

        Attempts previous = clients.getOrDefault(client, new Attempts(0, now.plus(WINDOW)));
        if (previous.count() >= MAX_ATTEMPTS) {
            return false;
        }
        clients.put(client, new Attempts(previous.count() + 1, previous.end()));
        return true;
    }

    /** Forgets the attempts of a client that has logged in. */
    public synchronized void reset(String client) {
        clients.remove(client);
    }
}
