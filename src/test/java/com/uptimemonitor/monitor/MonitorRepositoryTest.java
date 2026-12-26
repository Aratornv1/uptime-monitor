package com.uptimemonitor.monitor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.uptimemonitor.db.Database;
import com.uptimemonitor.db.TestDatabase;
import java.net.URI;
import java.sql.Statement;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class MonitorRepositoryTest {

    private final Database database = TestDatabase.migrated();
    private final MonitorRepository monitors = new MonitorRepository();

    @AfterEach
    void closeDatabase() {
        database.close();
    }

    @Test
    void savesAndFindsAMonitor() {
        Monitor saved = create(new Monitor(Monitor.UNSAVED_ID, "Сайт '; DROP TABLE monitors; --",
                URI.create("https://example.com/status?q=1"), Duration.ofMinutes(5), Duration.ofSeconds(15), 3));

        assertTrue(saved.id() > 0);
        assertEquals(Optional.of(saved), find(saved.id()));
    }

    @Test
    void returnsNothingForAnUnknownId() {
        assertEquals(Optional.empty(), find(999));
    }

    @Test
    void listsMonitorsByName() {
        Monitor second = create(monitor("B"));
        Monitor first = create(monitor("A"));

        assertEquals(List.of(first, second), database.withConnection(monitors::findAll));
    }

    @Test
    void updatesOnlyTheChosenMonitor() {
        Monitor other = create(monitor("Other"));
        Monitor changed = new Monitor(create(monitor("Old")).id(), "New", URI.create("http://example.org"),
                Duration.ofSeconds(30), Duration.ofSeconds(1), 10);

        assertTrue(update(changed));

        assertEquals(Optional.of(changed), find(changed.id()));
        assertEquals(Optional.of(other), find(other.id()));
        assertFalse(update(changed.withId(999)));
    }

    @Test
    void deletesAMonitor() {
        long id = create(monitor("Example")).id();

        assertTrue(delete(id));
        assertEquals(Optional.empty(), find(id));
        assertFalse(delete(id));
    }

    @Test
    void claimsEachDueMonitorOnce() {
        Monitor monitor = create(monitor("Example"));

        assertEquals(List.of(monitor), claim(10));
        assertEquals(List.of(), claim(10));

        execute("UPDATE monitors SET next_check_at = now() - interval '1 second'");
        assertEquals(List.of(monitor), claim(10));
    }

    @Test
    void plansTheNextCheckAfterTheInterval() {
        create(monitor("Example"));
        claim(1);

        assertEquals(1, execute("""
                UPDATE monitors SET name = name
                WHERE next_check_at BETWEEN now() + interval '55 seconds' AND now() + interval '60 seconds'
                """));
    }

    @Test
    void doesNotClaimPausedMonitors() {
        create(monitor("Example"));
        execute("UPDATE monitors SET paused = true");

        assertEquals(List.of(), claim(10));
    }

    @Test
    void claimsTheOldestMonitorsFirstWithinTheLimit() {
        Monitor late = create(monitor("Late"));
        Monitor later = create(monitor("Later"));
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
        return database.withConnection(connection -> monitors.claimDue(connection, limit));
    }

    private int execute(String sql) {
        return database.withConnection(connection -> {
            try (Statement statement = connection.createStatement()) {
                return statement.executeUpdate(sql);
            }
        });
    }

    private Monitor create(Monitor monitor) {
        return database.withConnection(connection -> monitors.create(connection, monitor));
    }

    private boolean update(Monitor monitor) {
        return database.withConnection(connection -> monitors.update(connection, monitor));
    }

    private boolean delete(long id) {
        return database.withConnection(connection -> monitors.delete(connection, id));
    }

    private Optional<Monitor> find(long id) {
        return database.withConnection(connection -> monitors.find(connection, id));
    }

    private static Monitor monitor(String name) {
        return Monitor.withDefaults(Monitor.UNSAVED_ID, name, URI.create("https://example.com"));
    }
}
