package com.uptimemonitor.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;

/**
 * One login of the admin.
 *
 * @param id the secret in the cookie
 * @param csrfToken the secret in every form; another site cannot know it
 */
public record Session(String id, String csrfToken, Instant expiresAt) {

    public boolean hasCsrfToken(String token) {
        return MessageDigest.isEqual(
                csrfToken.getBytes(StandardCharsets.UTF_8), token.getBytes(StandardCharsets.UTF_8));
    }

    /** Hides the secrets, so they cannot reach the log by accident. */
    @Override
    public String toString() {
        return "Session[expiresAt=" + expiresAt + "]";
    }
}
