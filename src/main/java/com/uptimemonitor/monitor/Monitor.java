package com.uptimemonitor.monitor;

import java.net.URI;
import java.time.Duration;
import java.util.Objects;

/** The settings of one monitored site. The limits match docs/requirements.md. */
public record Monitor(
        long id,
        String name,
        URI url,
        Duration interval,
        Duration timeout,
        int failureThreshold) {

    /** The ID of a monitor that is not in the database yet. */
    public static final long UNSAVED_ID = 0;

    public static final int MAX_NAME_LENGTH = 100;
    public static final int MAX_URL_LENGTH = 2_048;
    public static final Duration MIN_INTERVAL = Duration.ofSeconds(30);
    public static final Duration MAX_INTERVAL = Duration.ofDays(1);
    public static final Duration MIN_TIMEOUT = Duration.ofSeconds(1);
    public static final Duration MAX_TIMEOUT = Duration.ofSeconds(20);
    public static final int MIN_FAILURE_THRESHOLD = 1;
    public static final int MAX_FAILURE_THRESHOLD = 10;

    public static final Duration DEFAULT_INTERVAL = Duration.ofSeconds(60);
    public static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(10);
    public static final int DEFAULT_FAILURE_THRESHOLD = 2;

    public Monitor {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(url, "url");
        Objects.requireNonNull(interval, "interval");
        Objects.requireNonNull(timeout, "timeout");

        require(!name.isBlank() && name.length() <= MAX_NAME_LENGTH,
                "Name must have 1 to " + MAX_NAME_LENGTH + " characters");
        require(isHttp(url) && url.getHost() != null,
                "URL must start with http:// or https:// and contain a valid host");
        require(url.toString().length() <= MAX_URL_LENGTH,
                "URL must have at most " + MAX_URL_LENGTH + " characters");
        require(isBetween(interval, MIN_INTERVAL, MAX_INTERVAL),
                "Interval must be from " + MIN_INTERVAL.toSeconds() + " to " + MAX_INTERVAL.toSeconds() + " seconds");
        require(isBetween(timeout, MIN_TIMEOUT, MAX_TIMEOUT),
                "Timeout must be from " + MIN_TIMEOUT.toSeconds() + " to " + MAX_TIMEOUT.toSeconds() + " seconds");
        require(failureThreshold >= MIN_FAILURE_THRESHOLD && failureThreshold <= MAX_FAILURE_THRESHOLD,
                "Failure threshold must be from " + MIN_FAILURE_THRESHOLD + " to " + MAX_FAILURE_THRESHOLD);
    }

    /** Creates a monitor with the default interval, timeout, and failure threshold. */
    public static Monitor withDefaults(long id, String name, URI url) {
        return new Monitor(id, name, url, DEFAULT_INTERVAL, DEFAULT_TIMEOUT, DEFAULT_FAILURE_THRESHOLD);
    }

    public Monitor withId(long newId) {
        return new Monitor(newId, name, url, interval, timeout, failureThreshold);
    }

    private static boolean isHttp(URI url) {
        return "http".equalsIgnoreCase(url.getScheme()) || "https".equalsIgnoreCase(url.getScheme());
    }

    private static boolean isBetween(Duration value, Duration min, Duration max) {
        return value.compareTo(min) >= 0 && value.compareTo(max) <= 0;
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }
}
