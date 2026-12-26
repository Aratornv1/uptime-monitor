package com.uptimemonitor.monitor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.uptimemonitor.db.Database;
import com.uptimemonitor.db.TestDatabase;
import java.net.URI;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class MonitorScheduleTest {

    private final Database database = TestDatabase.migrated();
    private final MonitorSchedule schedule = new MonitorSchedule();

    @AfterEach
    void closeDatabase() {
        database.close();
    }

    @Test
    void claimsEachDueMonitorOnce() {
        Monitor monitor = create("Example");

        assertEquals(List.of(monitor), claim(10));
        assertEquals(List.of(), claim(10));

        execute("UPDATE monitors SET next_check_at = now() - interval '1 second'");
        assertEquals(List.of(monitor), claim(10));
    }

    @Test
    void plansTheNextCheckAfterTheInterval() {
        create("Example");
        claim(1);

        assertEquals(1, execute("""
                UPDATE monitors SET name = name
                WHERE next_check_at BETWEEN now() + interval '55 seconds' AND now() + interval '60 seconds'
                """));
    }

    @Test
    void doesNotClaimPausedMonitors() {
        create("Example");
        execute("UPDATE monitors SET paused = true");

        assertEquals(List.of(), claim(10));
    }

    @Test
    void claimsTheOldestMonitorsFirstWithinTheLimit() {
        Monitor late = create("Late");
        Monitor later = create("Later");
        execute("UPDATE monitors SET next_check_at = now() - interval '1 minute' WHERE name = 'Late'");

        assertEquals(List.of(late), claim(1));
        assertEquals(List.of(later), claim(1));
    }

    @Test
    void parallelWorkersNeverClaimTheSameMonitor() throws Exception {
        int count = 200;
        execute("INSERT INTO monitors (name, url) SELECT 'Test ' || n, 'https://example.com' FROM generate_series(1, "
                + count + ") AS n");
        Callable<List<Long>> worker = () -> {
            List<Long> ids = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                List<Monitor> claimed = claim(3);
                assertTrue(claimed.size() <= 3);
                claimed.forEach(monitor -> ids.add(monitor.id()));
            }
            return ids;
        };

        List<Long> all = new ArrayList<>();
        try (ExecutorService threads = Executors.newFixedThreadPool(4)) {
            for (Future<List<Long>> result : threads.invokeAll(Collections.nCopies(4, worker))) {
                all.addAll(result.get());
            }
        }

        assertEquals(count, all.size());
        assertEquals(count, Set.copyOf(all).size());
    }

    private List<Monitor> claim(int limit) {
        return database.withConnection(connection -> schedule.claimDue(connection, limit));
    }

    private int execute(String sql) {
        return database.withConnection(connection -> {
            try (Statement statement = connection.createStatement()) {
                return statement.executeUpdate(sql);
            }
        });
    }

    private Monitor create(String name) {
        Monitor monitor = Monitor.withDefaults(Monitor.UNSAVED_ID, name, URI.create("https://example.com"));
        return database.withConnection(connection -> new MonitorRepository().create(connection, monitor));
    }
}
