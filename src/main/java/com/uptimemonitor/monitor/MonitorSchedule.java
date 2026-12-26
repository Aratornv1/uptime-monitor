package com.uptimemonitor.monitor;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;

/** Decides in the database which monitors are due. */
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
}
