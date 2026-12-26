package com.uptimemonitor.alert;

import java.time.Duration;

/** A message was not delivered. The text of this exception is safe to log. */
public final class SendFailedException extends Exception {

    private static final long serialVersionUID = 1L;

    private final Duration retryAfter;

    /** @param retryAfter the shortest pause that the receiver asked for, or zero */
    public SendFailedException(String message, Duration retryAfter) {
        super(message);
        this.retryAfter = retryAfter;
    }

    public SendFailedException(String message) {
        this(message, Duration.ZERO);
    }

    public Duration retryAfter() {
        return retryAfter;
    }
}
