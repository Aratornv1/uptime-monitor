package com.uptimemonitor.monitor;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** Reads and writes the settings of monitors. The caller provides the connection and controls the transaction. */
public final class MonitorRepository {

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
            return MonitorRows.readAll(statement).stream().findFirst();
        }
    }

    public List<Monitor> findAll(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT * FROM monitors ORDER BY name, id")) {
            return MonitorRows.readAll(statement);
        }
    }

    /**
     * Saves the settings and returns {@code false} if the monitor does not exist. The next check is due
     * immediately, so the admin sees the effect of the change.
     */
    public boolean update(Connection connection, Monitor monitor) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE monitors
                SET name = ?, url = ?, interval_seconds = ?, timeout_seconds = ?, failure_threshold = ?, next_check_at = now()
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

    private static void setSettings(PreparedStatement statement, Monitor monitor) throws SQLException {
        statement.setString(1, monitor.name());
        statement.setString(2, monitor.url().toString());
        statement.setInt(3, Math.toIntExact(monitor.interval().toSeconds()));
        statement.setInt(4, Math.toIntExact(monitor.timeout().toSeconds()));
        statement.setInt(5, monitor.failureThreshold());
    }
}
