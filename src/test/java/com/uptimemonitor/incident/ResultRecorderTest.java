package com.uptimemonitor.incident;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.uptimemonitor.alert.AlertRepository;
import com.uptimemonitor.check.CheckError;
import com.uptimemonitor.check.CheckHistory;
import com.uptimemonitor.check.CheckRepository;
import com.uptimemonitor.check.CheckResult;
import com.uptimemonitor.check.DailyStatsRepository;
import com.uptimemonitor.db.Database;
import com.uptimemonitor.db.DatabaseException;
import com.uptimemonitor.db.TestDatabase;
import com.uptimemonitor.monitor.Monitor;
import com.uptimemonitor.monitor.MonitorRepository;
import com.uptimemonitor.monitor.MonitorStateRepository;
import java.net.URI;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class ResultRecorderTest {

    private static final Instant START = Instant.parse("2026-12-26T10:00:00Z");

    private final Database database = TestDatabase.migrated();
    private final ResultRecorder recorder = new ResultRecorder(database, new MonitorStateRepository(),
            new CheckHistory(new CheckRepository(), new DailyStatsRepository()), new IncidentRepository(), new AlertRepository());
    private final Monitor monitor = createMonitor(2);

    @AfterEach
    void closeDatabase() {
        database.close();
    }

    @Test
    void aSingleFailureDoesNotOpenAnIncident() {
        succeed(0);
        fail(60);
        succeed(120);

        assertEquals(List.of(), incidents());
        assertEquals("UP 0", state());
        assertEquals("", alerts());
    }

    @Test
    void opensAndClosesAnIncident() {
        succeed(0);
        fail(60);
        fail(120);
        fail(180);

        Incident open = incidents().getFirst();
        assertEquals(1, incidents().size());
        assertEquals(START.plusSeconds(60), open.startedAt());
        assertEquals(Optional.empty(), open.resolvedAt());
        assertEquals(CheckError.TIMEOUT, open.cause());
        assertEquals("DOWN 3", state());
        assertEquals("DOWN", alerts());

        succeed(240);

        assertEquals(Optional.of(START.plusSeconds(240)), incidents().getFirst().resolvedAt());
        assertEquals("UP 0", state());
        assertEquals("DOWN,RECOVERED", alerts());
    }

    @Test
    void anErrorCancelsAllChanges() {
        fail(0);
        execute("ALTER TABLE alerts RENAME TO alerts_missing");

        assertThrows(DatabaseException.class, () -> fail(60));

        assertEquals("1", query("SELECT count(*) FROM checks"));
        assertEquals("1", query("SELECT total FROM daily_stats"));
        assertEquals("PENDING 1", state());
        assertEquals(List.of(), incidents());
    }

    @Test
    void parallelResultsOpenOnlyOneIncident() throws Exception {
        Callable<Void> failure = () -> {
            fail(0);
            return null;
        };
        try (ExecutorService threads = Executors.newFixedThreadPool(8)) {
            for (Future<Void> result : threads.invokeAll(Collections.nCopies(8, failure))) {
                result.get();
            }
        }

        assertEquals(1, incidents().size());
        assertEquals("DOWN 8", state());
        assertEquals("DOWN", alerts());
    }

    @Test
    void ignoresAMonitorDeletedDuringTheCheck() {
        execute("DELETE FROM monitors");

        assertDoesNotThrow(() -> fail(0));
        assertEquals("0", query("SELECT count(*) FROM checks"));
    }

    private void succeed(int seconds) {
        recorder.onResult(monitor, CheckResult.answered(START.plusSeconds(seconds), 200, Duration.ofMillis(5)));
    }

    private void fail(int seconds) {
        recorder.onResult(monitor, CheckResult.failed(START.plusSeconds(seconds), CheckError.TIMEOUT));
    }

    private List<Incident> incidents() {
        return database.withConnection(
                connection -> new IncidentRepository().findRecent(connection, monitor.id(), 10));
    }

    private String state() {
        return query("SELECT status || ' ' || consecutive_failures FROM monitors");
    }

    private String alerts() {
        return query("SELECT coalesce(string_agg(kind, ',' ORDER BY id), '') FROM alerts");
    }

    private Monitor createMonitor(int failureThreshold) {
        Monitor settings = new Monitor(Monitor.UNSAVED_ID, "Example", URI.create("https://example.com"),
                Monitor.DEFAULT_INTERVAL, Monitor.DEFAULT_TIMEOUT, failureThreshold);
        return database.withConnection(connection -> new MonitorRepository().create(connection, settings));
    }

    private void execute(String sql) {
        database.withConnection(connection -> {
            try (Statement statement = connection.createStatement()) {
                return statement.execute(sql);
            }
        });
    }

    private String query(String sql) {
        return database.withConnection(connection -> {
            try (Statement statement = connection.createStatement(); ResultSet rows = statement.executeQuery(sql)) {
                rows.next();
                return rows.getString(1);
            }
        });
    }
}
