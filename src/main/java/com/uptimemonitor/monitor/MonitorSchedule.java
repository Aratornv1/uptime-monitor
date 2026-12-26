package com.uptimemonitor.monitor;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Decides in the database which monitors are due, and pauses them. */
public final class MonitorSchedule {

    /**
     * Takes at most {@code limit} monitors that are due and plans their next check. Another copy of
     * the service cannot take the same monitors, because the query skips rows that are locked.
     */
    public List<Monitor> claimDue(Connection connection, int limit) throws SQLException {
        // MATERIALIZED makes PostgreSQL run the inner query only once, so the limit is respected.
        try (PreparedStatement statement = connection.prepareStatement("""
                WITH due AS MATERIALIZED (
                    SELECT id
                    FROM monitors
                    WHERE NOT paused AND next_check_at <= now()
                    ORDER BY next_check_at
                    LIMIT ?
                    FOR UPDATE SKIP LOCKED
                )
                UPDATE monitors
                SET next_check_at = now() + make_interval(secs => interval_seconds)
                FROM due
                WHERE monitors.id = due.id
                RETURNING monitors.*
                """)) {
            statement.setInt(1, limit);
            return MonitorRows.readAll(statement);
        }
    }

    /** Stops checks and returns {@code false} if the monitor does not exist. */
    public boolean pause(Connection connection, long id) throws SQLException {
        return update(connection, "UPDATE monitors SET paused = true WHERE id = ?", id);
    }

    /** Starts checks again, beginning immediately. Returns {@code false} if the monitor does not exist. */
    public boolean resume(Connection connection, long id) throws SQLException {
        return update(connection, "UPDATE monitors SET paused = false, next_check_at = now() WHERE id = ?", id);
    }

    public Set<Long> findPausedIds(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT id FROM monitors WHERE paused");
                ResultSet rows = statement.executeQuery()) {
            Set<Long> ids = new HashSet<>();
            while (rows.next()) {
                ids.add(rows.getLong("id"));
            }
            return ids;
        }
    }

    private static boolean update(Connection connection, String sql, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            return statement.executeUpdate() == 1;
        }
    }
}
