package com.uptimemonitor.status;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.uptimemonitor.check.CheckError;
import com.uptimemonitor.check.CheckHistory;
import com.uptimemonitor.check.CheckRepository;
import com.uptimemonitor.check.CheckResult;
import com.uptimemonitor.check.DailyStatsRepository;
import com.uptimemonitor.check.DayStats;
import com.uptimemonitor.db.Database;
import com.uptimemonitor.db.TestDatabase;
import com.uptimemonitor.monitor.Monitor;
import com.uptimemonitor.monitor.MonitorRepository;
import com.uptimemonitor.monitor.MonitorStatus;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class StatusQueryTest {

    private static final LocalDate DAY = LocalDate.parse("2026-12-26");

    private final Database database = TestDatabase.migrated();
    private final StatusQuery query = new StatusQuery(database, new DailyStatsRepository());

    @AfterEach
    void closeDatabase() {
        database.close();
    }

    @Test
    void countsChecksByDayInUtc() {
        long id = createMonitor("Example");
        save(id, CheckResult.answered(Instant.parse("2026-12-24T12:00:00Z"), 200, Duration.ZERO));
        save(id, CheckResult.answered(Instant.parse("2026-12-25T23:59:59Z"), 200, Duration.ZERO));
        save(id, CheckResult.answered(Instant.parse("2026-12-26T00:00:00Z"), 200, Duration.ZERO));
        save(id, CheckResult.failed(Instant.parse("2026-12-26T00:01:00Z"), CheckError.TIMEOUT));

        MonitorOverview monitor = query.findAll(DAY.minusDays(1)).getFirst();

        assertEquals(List.of(new DayStats(DAY.minusDays(1), 1, 1), new DayStats(DAY, 2, 1)), monitor.uptime().days());
        assertEquals(Optional.of(Instant.parse("2026-12-26T00:01:00Z")), monitor.lastCheckedAt());
    }

    @Test
    void includesMonitorsWithoutChecks() {
        long second = createMonitor("B");
        long first = createMonitor("A");

        List<MonitorOverview> monitors = query.findAll(DAY);

        assertEquals(List.of(
                new MonitorOverview(first, "A", MonitorStatus.PENDING, false, Optional.empty(), new Uptime(List.of())),
                new MonitorOverview(second, "B", MonitorStatus.PENDING, false, Optional.empty(), new Uptime(List.of()))),
                monitors);
    }

    private long createMonitor(String name) {
        Monitor monitor = Monitor.withDefaults(Monitor.UNSAVED_ID, name, URI.create("https://example.com"));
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
