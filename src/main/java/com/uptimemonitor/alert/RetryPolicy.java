package com.uptimemonitor.alert;

import java.time.Duration;

/** Doubles the pause after each failed attempt, up to one hour. */
final class RetryPolicy {

    static final Duration FIRST_DELAY = Duration.ofSeconds(30);
    static final Duration MAX_DELAY = Duration.ofHours(1);

    private RetryPolicy() {
    }

    /**
     * @param attempts the number of failures before this one
     * @param requested the pause that the receiver asked for; it wins if it is longer
     */
    static Duration delay(int attempts, Duration requested) {
        // More than 7 doublings are already longer than the maximum, and a large shift would overflow.
        Duration delay = FIRST_DELAY.multipliedBy(1L << Math.min(attempts, 7));
        if (delay.compareTo(MAX_DELAY) > 0) {
            delay = MAX_DELAY;
        }
        return delay.compareTo(requested) >= 0 ? delay : requested;
    }
}
