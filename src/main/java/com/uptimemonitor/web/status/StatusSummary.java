package com.uptimemonitor.web.status;

import com.uptimemonitor.monitor.MonitorStatus;
import com.uptimemonitor.status.MonitorOverview;
import java.util.List;

/** Describes the state of all sites in one sentence. */
final class StatusSummary {

    private StatusSummary() {
    }

    static String describe(List<MonitorOverview> monitors) {
        if (monitors.isEmpty()) {
            return "No sites are monitored yet";
        }
        List<MonitorOverview> active = monitors.stream().filter(monitor -> !monitor.paused()).toList();
        if (active.isEmpty()) {
            return "All checks are paused";
        }
        long down = count(active, MonitorStatus.DOWN);
        if (down > 0) {
            return down + " of " + active.size() + (active.size() == 1 ? " site" : " sites")
                    + (down == 1 ? " is down" : " are down");
        }
        if (count(active, MonitorStatus.PENDING) > 0) {
            return "Waiting for the first results";
        }
        return active.size() == 1 ? "The site is working" : "All " + active.size() + " sites are working";
    }

    private static long count(List<MonitorOverview> monitors, MonitorStatus status) {
        return monitors.stream().filter(monitor -> monitor.status() == status).count();
    }
}
