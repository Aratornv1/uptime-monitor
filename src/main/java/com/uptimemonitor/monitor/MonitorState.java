package com.uptimemonitor.monitor;

import java.util.Objects;

/** The current state of a monitor: its status and the number of failed checks in a row. */
public record MonitorState(MonitorStatus status, int consecutiveFailures) {

    public static final MonitorState INITIAL = new MonitorState(MonitorStatus.PENDING, 0);

    public MonitorState {
        Objects.requireNonNull(status, "status");
        if (consecutiveFailures < 0) {
            throw new IllegalArgumentException("The number of failures must not be negative");
        }
    }
}
