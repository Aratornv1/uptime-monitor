package com.uptimemonitor.db;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Statement;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Checks the rules that PostgreSQL must enforce even if the Java code has a bug. */
class SchemaTest {

    private final Database database = TestDatabase.migrated();

    @BeforeEach
    void createMonitor() {
        execute("INSERT INTO monitors (name, url) VALUES ('Example', 'https://example.com')");
    }

    @AfterEach
    void closeDatabase() {
        database.close();
    }

    @Test
    void allowsOnlyOneOpenIncidentForEachMonitor() {
        String open = "INSERT INTO incidents (monitor_id, started_at, cause) VALUES (1, now(), 'TIMEOUT')";
        execute(open);

        DatabaseException error = assertThrows(DatabaseException.class, () -> execute(open));
        assertTrue(error.getMessage().contains("incidents_one_open_idx"));

        execute("UPDATE incidents SET resolved_at = now()");
        assertDoesNotThrow(() -> execute(open));
    }

    @Test
    void allowsOnlyOneAlertOfEachKindForAnIncident() {
        execute("INSERT INTO incidents (monitor_id, started_at, cause) VALUES (1, now(), 'TIMEOUT')");
        execute("INSERT INTO alerts (incident_id, kind) VALUES (1, 'DOWN'), (1, 'RECOVERED')");

        assertThrows(DatabaseException.class, () -> execute("INSERT INTO alerts (incident_id, kind) VALUES (1, 'DOWN')"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "interval_seconds = 29", "timeout_seconds = 21", "failure_threshold = 0", "status = 'BROKEN'", "name = ''"
    })
    void rejectsInvalidMonitorValues(String change) {
        assertThrows(DatabaseException.class, () -> execute("UPDATE monitors SET " + change));
    }

    private void execute(String sql) {
        database.withConnection(connection -> {
            try (Statement statement = connection.createStatement()) {
                return statement.execute(sql);
            }
        });
    }
}
