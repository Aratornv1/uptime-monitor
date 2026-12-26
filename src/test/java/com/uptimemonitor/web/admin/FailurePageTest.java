package com.uptimemonitor.web.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.uptimemonitor.alert.AlertRepository;
import com.uptimemonitor.auth.PasswordHash;
import com.uptimemonitor.check.CheckError;
import com.uptimemonitor.check.CheckHistory;
import com.uptimemonitor.check.CheckRepository;
import com.uptimemonitor.check.CheckResult;
import com.uptimemonitor.check.DailyStatsRepository;
import com.uptimemonitor.config.AdminConfig;
import com.uptimemonitor.db.Database;
import com.uptimemonitor.db.TestDatabase;
import com.uptimemonitor.incident.IncidentRepository;
import com.uptimemonitor.incident.ResultRecorder;
import com.uptimemonitor.monitor.Monitor;
import com.uptimemonitor.monitor.MonitorRepository;
import com.uptimemonitor.monitor.MonitorStateRepository;
import com.uptimemonitor.net.TargetPolicy;
import com.uptimemonitor.web.Website;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class FailurePageTest {

    private static final PasswordHash PASSWORD = PasswordHash.of("correct password".toCharArray());
    // A time with microseconds, so the incident and the check must round it the same way.
    private static final Instant START = Instant.parse("2026-12-26T10:00:00.123456789Z");

    private final Database database = TestDatabase.migrated();
    private final Browser browser = new Browser(Website.create(new AdminRoutes(new AdminConfig(PASSWORD, true),
            Clock.systemUTC(), database, new MonitorRepository(), TargetPolicy.ALLOW_ALL)));
    private final ResultRecorder recorder = new ResultRecorder(database, new MonitorStateRepository(),
            new CheckHistory(new CheckRepository(), new DailyStatsRepository()), new IncidentRepository(),
            new AlertRepository());

    @AfterEach
    void closeDatabase() {
        database.close();
    }

    @Test
    void needsALogin() {
        assertEquals(303, browser.get("/admin/failures").status());
    }

    @Test
    void showsTheRequestsThatFailed() {
        Monitor monitor = database.withConnection(connection -> new MonitorRepository().create(connection,
                Monitor.withDefaults(Monitor.UNSAVED_ID, "<Shop>", URI.create("https://example.com/?a=1&b=2"))));
        recorder.onResult(monitor, CheckResult.answered(START, 500, Duration.ofMillis(42)));
        recorder.onResult(monitor, CheckResult.failed(START.plusSeconds(60), CheckError.TIMEOUT));
        recorder.onResult(monitor, CheckResult.failed(START.plusSeconds(120), CheckError.DNS_ERROR));
        recorder.onResult(monitor, CheckResult.answered(START.plusSeconds(180), 200, Duration.ofMillis(5)));
        browser.post("/login", Map.of("password", "correct password"));

        String page = Browser.text(browser.get("/admin/failures"));

        assertTrue(page.contains("&lt;Shop&gt;"));
        assertFalse(page.contains("<Shop>"));
        assertTrue(page.contains("GET https://example.com/?a=1&amp;b=2"));
        assertTrue(page.contains("HTTP 500 Internal Server Error"));
        assertTrue(page.contains("Answered in 42 ms. <strong>An outage started here.</strong>"));
        assertTrue(page.contains("No answer, time limit 10 s"));
        assertTrue(page.indexOf("DNS error") < page.indexOf("timeout"));
        assertEquals(1, page.split("An outage started here", -1).length - 1);
        assertFalse(page.contains("Answered in 5 ms"));
    }
}
