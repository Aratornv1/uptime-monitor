package com.uptimemonitor.monitor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.uptimemonitor.db.Database;
import com.uptimemonitor.db.TestDatabase;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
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
