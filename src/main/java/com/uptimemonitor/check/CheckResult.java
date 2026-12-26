package com.uptimemonitor.check;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * The outcome of one check. The status code and the response time are present only if the site
 * answered. The error is present only if the check failed.
 */
public record CheckResult(
        Instant checkedAt,
        OptionalInt statusCode,
        Optional<Duration> responseTime,
        Optional<CheckError> error) {

    public CheckResult {
        Objects.requireNonNull(checkedAt, "checkedAt");
        Objects.requireNonNull(statusCode, "statusCode");
        Objects.requireNonNull(responseTime, "responseTime");
        Objects.requireNonNull(error, "error");
        if (statusCode.isPresent() != responseTime.isPresent()) {
            throw new IllegalArgumentException("A status code and a response time must be present together");
        }
        if (statusCode.isEmpty() && error.isEmpty()) {
            throw new IllegalArgumentException("A check without a response must have an error");
        }
    }

    /** Creates a result for a site that answered. The status code decides whether the check succeeded. */
    public static CheckResult answered(Instant checkedAt, int statusCode, Duration responseTime) {
        boolean success = statusCode >= 200 && statusCode < 400;
        return new CheckResult(
                checkedAt,
                OptionalInt.of(statusCode),
                Optional.of(responseTime),
                success ? Optional.empty() : Optional.of(CheckError.HTTP_STATUS));
    }

    /** Creates a result for a site that did not answer. */
    public static CheckResult failed(Instant checkedAt, CheckError error) {
        return new CheckResult(checkedAt, OptionalInt.empty(), Optional.empty(), Optional.of(error));
    }

    public boolean success() {
        return error.isEmpty();
    }
}
