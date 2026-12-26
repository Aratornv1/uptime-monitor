package com.uptimemonitor.status;

import com.uptimemonitor.check.TimeBucket;
import com.uptimemonitor.incident.Incident;
import com.uptimemonitor.monitor.MonitorStatus;
import java.time.Instant;
import java.util.List;

/**
 * What visitors may see on the page of one monitor. The URL is left out on purpose.
 *
 * @param since the start of the first period of the chart
 */
public record MonitorDetails(
        String name,
        MonitorStatus status,
        boolean paused,
        Instant since,
        List<TimeBucket> responseTimes,
        List<Incident> incidents) {
}
