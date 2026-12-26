package com.uptimemonitor.web.status;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.uptimemonitor.check.DayStats;
import com.uptimemonitor.monitor.MonitorStatus;
import com.uptimemonitor.status.MonitorOverview;
import com.uptimemonitor.status.Uptime;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class StatusPageTest {

    private static final LocalDate TODAY = LocalDate.parse("2026-12-26");

    @Test
    void escapesNames() {
        String page = render(monitor("<script>alert(1)</script>", MonitorStatus.UP, false));

        assertFalse(page.contains("<script>"));
        assertTrue(page.contains("&lt;script&gt;alert(1)&lt;/script&gt;"));
    }

    @Test
    void showsEveryDayAndMarksMissingData() {
        String page = render(monitor("Example", MonitorStatus.UP, false,
                new DayStats(TODAY.minusDays(1), 4, 3), new DayStats(TODAY, 2, 2)));

        assertEquals(30, page.split("<g>", -1).length - 1);
        assertTrue(page.contains("<title>24 Dec: no data</title>"));
        assertTrue(page.contains("<title>25 Dec: 75%</title>"));
        assertTrue(page.contains("<title>26 Dec: 100%</title>"));
        assertTrue(page.contains("<strong>83.33%</strong> uptime"));
    }

    @Test
    void showsProblemsFirst() {
        String page = render(
                monitor("Alpha", MonitorStatus.UP, false),
                monitor("Beta", MonitorStatus.DOWN, true),
                monitor("Gamma", MonitorStatus.DOWN, false));

        assertTrue(page.indexOf("Gamma") < page.indexOf("Alpha"));
        assertTrue(page.indexOf("Alpha") < page.indexOf("Beta"));
        assertTrue(page.contains("Paused"));
    }

    @Test
    void summarizesAllSites() {
        MonitorOverview up = monitor("Up", MonitorStatus.UP, false);
        MonitorOverview down = monitor("Down", MonitorStatus.DOWN, false);
        MonitorOverview pending = monitor("Pending", MonitorStatus.PENDING, false);
        MonitorOverview paused = monitor("Paused", MonitorStatus.DOWN, true);

        assertEquals("No sites are monitored yet", StatusSummary.describe(List.of()));
        assertEquals("All checks are paused", StatusSummary.describe(List.of(paused)));
        assertEquals("The site is working", StatusSummary.describe(List.of(up, paused)));
        assertEquals("All 2 sites are working", StatusSummary.describe(List.of(up, up)));
        assertEquals("Waiting for the first results", StatusSummary.describe(List.of(up, pending)));
        assertEquals("1 of 1 site is down", StatusSummary.describe(List.of(down)));
        assertEquals("2 of 3 sites are down", StatusSummary.describe(List.of(down, down, up)));
    }

    private static String render(MonitorOverview... monitors) {
        return StatusPage.render(List.of(monitors), TODAY.minusDays(29), TODAY);
    }

    private static MonitorOverview monitor(String name, MonitorStatus status, boolean paused, DayStats... days) {
        return new MonitorOverview(1, name, status, paused,
                Optional.of(Instant.parse("2026-12-26T10:00:00Z")), new Uptime(List.of(days)));
    }
}
