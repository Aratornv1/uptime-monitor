package com.uptimemonitor.maintenance;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.uptimemonitor.db.Database;
import com.uptimemonitor.db.TestDatabase;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class CheckCleanupTest {

    private final Database database = TestDatabase.migrated();
    private final CheckCleanup cleanup = new CheckCleanup(database,
            Clock.fixed(Instant.parse("2026-12-26T00:00:00Z"), ZoneOffset.UTC));

    @AfterEach
    void closeDatabase() {
        database.close();
    }

    @Test
    void deletesOnlyOldChecks() {
        execute("INSERT INTO monitors (name, url) VALUES ('Example', 'https://example.com')");
        // More than one batch of old rows, and one row that is exactly at the limit.
        execute("INSERT INTO checks (monitor_id, checked_at, success) "
                + "SELECT id, '2026-10-01T00:00:00Z', true FROM monitors, generate_series(1, "
                + (CheckCleanup.BATCH_SIZE + 7) + ")");
        execute("INSERT INTO checks (monitor_id, checked_at, success) "
                + "SELECT id, '2026-11-21T00:00:00Z', true FROM monitors");

        assertEquals(CheckCleanup.BATCH_SIZE + 7, cleanup.run());
        assertEquals(1, count());
        assertEquals(0, cleanup.run());
    }

    private void execute(String sql) {
        database.withConnection(connection -> {
            try (Statement statement = connection.createStatement()) {
                return statement.execute(sql);
            }
        });
    }

    private int count() {
        return database.withConnection(connection -> {
            try (Statement statement = connection.createStatement();
                    ResultSet rows = statement.executeQuery("SELECT count(*) FROM checks")) {
                rows.next();
                return rows.getInt(1);
            }
        });
    }
}
