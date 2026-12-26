package com.uptimemonitor.incident;

import com.uptimemonitor.check.CheckError;
import java.time.Instant;
import java.util.Optional;

/** One period of downtime. An incident without an end is still open. */
public record Incident(long id, long monitorId, Instant startedAt, Optional<Instant> resolvedAt, CheckError cause) {
}
