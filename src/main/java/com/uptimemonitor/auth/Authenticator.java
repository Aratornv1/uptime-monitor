package com.uptimemonitor.auth;

import java.util.concurrent.Semaphore;

/** Decides whether a login attempt succeeds. */
public final class Authenticator {

    /** The result of an attempt. */
    public sealed interface Result {
        record Success(Session session) implements Result {
        }

        record WrongPassword() implements Result {
        }

        record TooManyAttempts() implements Result {
        }
    }

    /** Hashing is slow on purpose. One at a time leaves the other processor cores for the checks. */
    private final Semaphore hashing = new Semaphore(1);

    private final PasswordHash passwordHash;
    private final LoginLimiter limiter;
    private final SessionStore sessions;

    public Authenticator(PasswordHash passwordHash, LoginLimiter limiter, SessionStore sessions) {
        this.passwordHash = passwordHash;
        this.limiter = limiter;
        this.sessions = sessions;
    }

    /** @param client identifies who is trying, for example by the network address */
    public Result logIn(String client, String password) {
        if (!limiter.tryAttempt(client)) {
            return new Result.TooManyAttempts();
        }
        hashing.acquireUninterruptibly();
        try {
            if (!passwordHash.matches(password.toCharArray())) {
                return new Result.WrongPassword();
            }
        } finally {
            hashing.release();
        }
        limiter.reset(client);
        return new Result.Success(sessions.create());
    }
}
