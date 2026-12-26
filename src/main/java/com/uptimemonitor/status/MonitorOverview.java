package com.uptimemonitor.status;

import com.uptimemonitor.monitor.MonitorStatus;
import java.time.Instant;
import java.util.Optional;

/** What visitors may see about a monitor. The URL is left out on purpose. */
public record MonitorOverview(
        long id,
        String name,
        MonitorStatus status,
        boolean paused,
        Optional<Instant> lastCheckedAt,
        Uptime uptime) {
}
