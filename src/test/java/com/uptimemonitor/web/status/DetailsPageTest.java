package com.uptimemonitor.web.status;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.uptimemonitor.check.CheckError;
import com.uptimemonitor.check.CheckHistory;
import com.uptimemonitor.check.CheckRepository;
import com.uptimemonitor.check.CheckResult;
import com.uptimemonitor.check.DailyStatsRepository;
import com.uptimemonitor.check.ResponseTimes;
import com.uptimemonitor.check.TimeBucket;
import com.uptimemonitor.db.Database;
import com.uptimemonitor.db.TestDatabase;
import com.uptimemonitor.incident.IncidentRepository;
import com.uptimemonitor.monitor.Monitor;
import com.uptimemonitor.monitor.MonitorRepository;
import com.uptimemonitor.status.DetailsQuery;
import com.uptimemonitor.status.MonitorDetails;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DetailsPageTest {

    private static final Instant NOW = Instant.parse("2026-12-26T12:00:00Z");

    private final Database database = TestDatabase.migrated();
    private final DetailsQuery query = new DetailsQuery(database, new ResponseTimes(), new IncidentRepository());

    @AfterEach
    void closeDatabase() {
        database.close();
    }

    @Test
    void summarizesTheLastDayByHalfHours() {
        long id = createMonitor("<b>Shop</b>");
        save(id, answered("2026-12-25T11:59:00Z", 999));
        save(id, answered("2026-12-26T10:01:00Z", 100));
        save(id, answered("2026-12-26T10:29:00Z", 300));
        save(id, CheckResult.failed(Instant.parse("2026-12-26T11:00:00Z"), CheckError.TIMEOUT));
        database.withConnection(connection -> new IncidentRepository()
                .open(connection, id, Instant.parse("2026-12-26T11:00:00Z"), CheckError.TIMEOUT));

        MonitorDetails details = query.find(id, NOW).orElseThrow();

        assertEquals(List.of(
                new TimeBucket(Instant.parse("2026-12-26T10:00:00Z"), OptionalInt.of(200), 0, 2),
                new TimeBucket(Instant.parse("2026-12-26T11:00:00Z"), OptionalInt.empty(), 1, 1)),
                details.responseTimes());
        String page = DetailsPage.render(details);
        assertTrue(page.contains("26 Dec, 10:00 UTC: 200 ms"));
        assertTrue(page.contains("class=\"failed\""));
        assertTrue(page.contains("ongoing"));
        assertTrue(page.contains("&lt;b&gt;Shop&lt;/b&gt;"));
        assertFalse(page.contains("secret.example.com"));
    }

    @Test
    void explainsThatThereIsNoData() {
        String page = DetailsPage.render(query.find(createMonitor("New"), NOW).orElseThrow());

        assertTrue(page.contains("no checks in the last 24 hours"));
        assertTrue(page.contains("No incidents have been recorded"));
    }

    @Test
    void findsNothingForAMissingMonitor() {
        assertEquals(Optional.empty(), query.find(999, NOW));
    }

    @ParameterizedTest
    @CsvSource({"0, 100", "100, 100", "101, 200", "450, 500", "501, 1000", "19000, 20000"})
    void roundsTheTopOfTheAxis(int max, int expected) {
        assertEquals(expected, ResponseChart.axisTop(max));
    }

    private static CheckResult answered(String time, int millis) {
        return CheckResult.answered(Instant.parse(time), 200, Duration.ofMillis(millis));
    }

    private long createMonitor(String name) {
        Monitor monitor = Monitor.withDefaults(Monitor.UNSAVED_ID, name, URI.create("https://secret.example.com"));
        return database.withConnection(connection -> new MonitorRepository().create(connection, monitor)).id();
    }

    private void save(long id, CheckResult result) {
        CheckHistory history = new CheckHistory(new CheckRepository(), new DailyStatsRepository());
        database.inTransaction(connection -> {
            history.save(connection, id, result);
            return null;
        });
    }
}
