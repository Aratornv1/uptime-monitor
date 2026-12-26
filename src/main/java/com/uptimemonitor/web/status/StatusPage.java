package com.uptimemonitor.web.status;

import com.uptimemonitor.monitor.MonitorStatus;
import com.uptimemonitor.status.MonitorOverview;
import com.uptimemonitor.web.html.Html;
import com.uptimemonitor.web.html.Page;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/** Creates the HTML of the public status page. */
final class StatusPage {

    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("d MMMM yyyy, HH:mm 'UTC'", Locale.ENGLISH).withZone(ZoneOffset.UTC);

    private StatusPage() {
    }

    static String render(List<MonitorOverview> monitors, LocalDate firstDay, LocalDate lastDay) {
        String summary = StatusSummary.describe(monitors);
        String rows = monitors.stream()
                .sorted(Comparator.comparingInt(StatusPage::urgency))
                .map(monitor -> row(monitor, firstDay, lastDay))
                .collect(Collectors.joining("\n"));
        String list = monitors.isEmpty() ? "" : "<ul class=\"monitors\">\n" + rows + "\n</ul>";
        return Page.forVisitors(summary, "<h1>" + summary + "</h1>\n" + lastCheck(monitors) + list);
    }

    /** Problems come first. Monitors with the same urgency keep their order by name. */
    private static int urgency(MonitorOverview monitor) {
        if (monitor.paused()) {
            return 3;
        }
        return switch (monitor.status()) {
            case DOWN -> 0;
            case PENDING -> 1;
            case UP -> 2;
        };
    }

    private static String lastCheck(List<MonitorOverview> monitors) {
        return monitors.stream()
                .flatMap(monitor -> monitor.lastCheckedAt().stream())
                .max(Comparator.naturalOrder())
                .map(StatusPage::lastCheck)
                .orElse("");
    }

    private static String lastCheck(Instant time) {
        return "<p class=\"last-check\">Last check: <time datetime=\"" + time + "\">" + TIME.format(time) + "</time></p>\n";
    }

    private static String row(MonitorOverview monitor, LocalDate firstDay, LocalDate lastDay) {
        String uptime = monitor.uptime().percent()
                .map(percent -> "<strong>" + percent.toPlainString() + "%</strong> uptime")
                .orElse("No data yet");
        boolean down = !monitor.paused() && monitor.status() == MonitorStatus.DOWN;
        return """
                <li class="monitor%s">
                <div class="monitor-head"><h2><a href="/monitors/%d">%s</a></h2>%s</div>
                %s
                <p class="monitor-foot"><span>30 days ago</span><span>%s</span><span>Today</span></p>
                </li>""".formatted(
                down ? " monitor-down" : "",
                monitor.id(),
                Html.escape(monitor.name()),
                StatusBadge.render(monitor.status(), monitor.paused()),
                UptimeBars.render(monitor.uptime(), firstDay, lastDay),
                uptime);
    }
}
