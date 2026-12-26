package com.uptimemonitor.monitor;

import java.net.URI;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Reads and writes monitors. The caller provides the connection and controls the transaction. */
public final class MonitorRepository {

    /** The values that decide how a new result changes a monitor. */
    public record LockedMonitor(MonitorState state, int failureThreshold) {
    }

    /** Saves a new monitor and returns it with its ID. The first check is due immediately. */
    public Monitor create(Connection connection, Monitor monitor) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO monitors (name, url, interval_seconds, timeout_seconds, failure_threshold)
                VALUES (?, ?, ?, ?, ?)
                RETURNING id
                """)) {
            setSettings(statement, monitor);
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return monitor.withId(rows.getLong("id"));
            }
        }
    }

    public Optional<Monitor> find(Connection connection, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT * FROM monitors WHERE id = ?")) {
            statement.setLong(1, id);
            return readAll(statement).stream().findFirst();
        }
    }

    public List<Monitor> findAll(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT * FROM monitors ORDER BY name, id")) {
            return readAll(statement);
        }
    }

    /** Saves the settings and returns {@code false} if the monitor does not exist. */
    public boolean update(Connection connection, Monitor monitor) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE monitors
                SET name = ?, url = ?, interval_seconds = ?, timeout_seconds = ?, failure_threshold = ?
                WHERE id = ?
                """)) {
            setSettings(statement, monitor);
            statement.setLong(6, monitor.id());
            return statement.executeUpdate() == 1;
        }
    }

    /** Deletes the monitor with its history and returns {@code false} if it does not exist. */
    public boolean delete(Connection connection, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("DELETE FROM monitors WHERE id = ?")) {
            statement.setLong(1, id);
            return statement.executeUpdate() == 1;
        }
    }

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
            return readAll(statement);
        }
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

    public void updateState(Connection connection, long id, MonitorState state) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE monitors SET status = ?, consecutive_failures = ? WHERE id = ?")) {
            statement.setString(1, state.status().name());
            statement.setInt(2, state.consecutiveFailures());
            statement.setLong(3, id);
            statement.executeUpdate();
        }
    }

    private static void setSettings(PreparedStatement statement, Monitor monitor) throws SQLException {
        statement.setString(1, monitor.name());
        statement.setString(2, monitor.url().toString());
        statement.setInt(3, Math.toIntExact(monitor.interval().toSeconds()));
        statement.setInt(4, Math.toIntExact(monitor.timeout().toSeconds()));
        statement.setInt(5, monitor.failureThreshold());
    }

    private static List<Monitor> readAll(PreparedStatement statement) throws SQLException {
        try (ResultSet rows = statement.executeQuery()) {
            List<Monitor> monitors = new ArrayList<>();
            while (rows.next()) {
                monitors.add(new Monitor(
                        rows.getLong("id"),
                        rows.getString("name"),
                        URI.create(rows.getString("url")),
                        Duration.ofSeconds(rows.getInt("interval_seconds")),
                        Duration.ofSeconds(rows.getInt("timeout_seconds")),
                        rows.getInt("failure_threshold")));
            }
            return monitors;
        }
    }
}
