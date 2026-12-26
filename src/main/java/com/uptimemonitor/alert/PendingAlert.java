package com.uptimemonitor.alert;

import com.uptimemonitor.check.CheckError;
import java.time.Instant;
import java.util.Optional;

/** An alert that must be sent, with the facts for its message. */
public record PendingAlert(
        long id,
        AlertKind kind,
        String monitorName,
        CheckError cause,
        Instant startedAt,
        Optional<Instant> resolvedAt,
        int attempts) {
}
