package com.uptimemonitor.check;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.uptimemonitor.db.Database;
import com.uptimemonitor.db.DatabaseException;
import com.uptimemonitor.db.TestDatabase;
import com.uptimemonitor.monitor.Monitor;
import com.uptimemonitor.monitor.MonitorRepository;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class CheckRepositoryTest {

    private static final Instant NOW = Instant.parse("2026-12-26T10:00:00Z");

    private final Database database = TestDatabase.migrated();
    private final MonitorRepository monitors = new MonitorRepository();
    private final CheckRepository checks = new CheckRepository();
    private final long monitorId = createMonitor();

    @AfterEach
    void closeDatabase() {
        database.close();
    }

    @Test
    void keepsEveryKindOfResult() {
        List<CheckResult> results = List.of(
                CheckResult.answered(NOW, 200, Duration.ofMillis(120)),
                CheckResult.answered(NOW.plusSeconds(60), 503, Duration.ZERO),
                CheckResult.failed(NOW.plusSeconds(120), CheckError.TIMEOUT));
        results.forEach(result -> insert(monitorId, result));

        assertEquals(results, findSince(monitorId, NOW));
    }

    @Test
    void returnsOnlyRecentResultsOfTheChosenMonitor() {
        CheckResult old = CheckResult.answered(NOW.minusSeconds(1), 200, Duration.ofMillis(1));
        CheckResult recent = CheckResult.answered(NOW, 200, Duration.ofMillis(2));
        insert(monitorId, old);
        insert(monitorId, recent);
        insert(createMonitor(), recent);

        assertEquals(List.of(recent), findSince(monitorId, NOW));
    }

    @Test
    void deletesResultsTogetherWithTheMonitor() {
        insert(monitorId, CheckResult.failed(NOW, CheckError.DNS_ERROR));

        database.withConnection(connection -> monitors.delete(connection, monitorId));

        assertEquals(List.of(), findSince(monitorId, NOW));
    }

    @Test
    void rejectsAResultForAnUnknownMonitor() {
        assertThrows(DatabaseException.class, () -> insert(999, CheckResult.failed(NOW, CheckError.TIMEOUT)));
    }

    private void insert(long id, CheckResult result) {
        database.withConnection(connection -> {
            checks.insert(connection, id, result);
            return null;
        });
    }

    private List<CheckResult> findSince(long id, Instant since) {
        return database.withConnection(connection -> checks.findSince(connection, id, since));
    }

    private long createMonitor() {
        Monitor monitor = Monitor.withDefaults(Monitor.UNSAVED_ID, "Example", URI.create("https://example.com"));
        return database.withConnection(connection -> monitors.create(connection, monitor)).id();
    }
}
