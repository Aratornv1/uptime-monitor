package com.uptimemonitor.monitor;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/** Reads and writes the state of monitors. The caller provides the connection and controls the transaction. */
public final class MonitorStateRepository {

    /** The values that decide how a new result changes a monitor. */
    public record LockedMonitor(MonitorState state, int failureThreshold) {
    }

    /** Locks the monitor until the end of the transaction. Returns nothing if it does not exist. */
    public Optional<LockedMonitor> lock(Connection connection, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT status, consecutive_failures, failure_threshold
                FROM monitors
                WHERE id = ?
                FOR UPDATE
                """)) {
            statement.setLong(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return Optional.empty();
                }
                MonitorState state = new MonitorState(
                        MonitorStatus.valueOf(rows.getString("status")), rows.getInt("consecutive_failures"));
                return Optional.of(new LockedMonitor(state, rows.getInt("failure_threshold")));
            }
        }
    }

    public void update(Connection connection, long id, MonitorState state) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE monitors SET status = ?, consecutive_failures = ? WHERE id = ?")) {
            statement.setString(1, state.status().name());
            statement.setInt(2, state.consecutiveFailures());
            statement.setLong(3, id);
            statement.executeUpdate();
        }
    }
}
