package com.uptimemonitor.alert;

import com.uptimemonitor.check.CheckError;
import com.uptimemonitor.db.Database;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Reads the alerts that wait to be sent and records what happened to them. */
public final class Outbox implements AlertQueue {

    /** A claimed alert is hidden from other workers for this long. It must cover one batch of sends. */
    static final Duration LEASE = Duration.ofMinutes(2);

    private final Database database;

    public Outbox(Database database) {
        this.database = database;
    }

    /**
     * Claims unsent alerts that are due. An alert waits for the earlier one of the same incident, so
     * "working again" can never arrive before "is down".
     */
    @Override
    public List<PendingAlert> claim(int limit) {
        return database.withConnection(connection -> claim(connection, limit));
    }

    private static List<PendingAlert> claim(Connection connection, int limit) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                WITH due AS MATERIALIZED (
                    SELECT a.id
                    FROM alerts a
                    WHERE a.sent_at IS NULL AND a.next_attempt_at <= now()
                      AND NOT EXISTS (SELECT 1 FROM alerts earlier
                                      WHERE earlier.incident_id = a.incident_id AND earlier.id < a.id
                                        AND earlier.sent_at IS NULL)
                    ORDER BY a.id
                    LIMIT ?
                    FOR UPDATE SKIP LOCKED
                ), claimed AS (
                    UPDATE alerts SET next_attempt_at = now() + make_interval(secs => ?)
                    FROM due WHERE alerts.id = due.id
                    RETURNING alerts.*
                )
                SELECT c.id, c.kind, c.attempts, m.name, i.cause, i.started_at, i.resolved_at
                FROM claimed c
                JOIN incidents i ON i.id = c.incident_id
                JOIN monitors m ON m.id = i.monitor_id
                ORDER BY c.id
                """)) {
            statement.setInt(1, limit);
            statement.setLong(2, LEASE.toSeconds());
            try (ResultSet rows = statement.executeQuery()) {
                List<PendingAlert> alerts = new ArrayList<>();
                while (rows.next()) {
                    alerts.add(read(rows));
                }
                return alerts;
            }
        }
    }

    @Override
    public void markSent(long id) {
        database.withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE alerts SET sent_at = now(), attempts = attempts + 1, last_error = NULL WHERE id = ?")) {
                statement.setLong(1, id);
                return statement.executeUpdate();
            }
        });
    }

    @Override
    public void markFailed(long id, Duration delay, String error) {
        database.withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement("""
                    UPDATE alerts
                    SET attempts = attempts + 1, next_attempt_at = now() + make_interval(secs => ?), last_error = ?
                    WHERE id = ?
                    """)) {
                statement.setLong(1, delay.toSeconds());
                statement.setString(2, error);
                statement.setLong(3, id);
                return statement.executeUpdate();
            }
        });
    }

    private static PendingAlert read(ResultSet rows) throws SQLException {
        return new PendingAlert(
                rows.getLong("id"),
                AlertKind.valueOf(rows.getString("kind")),
                rows.getString("name"),
                CheckError.valueOf(rows.getString("cause")),
                instant(rows, "started_at").orElseThrow(),
                instant(rows, "resolved_at"),
                rows.getInt("attempts"));
    }

    private static Optional<Instant> instant(ResultSet rows, String column) throws SQLException {
        return Optional.ofNullable(rows.getObject(column, OffsetDateTime.class)).map(OffsetDateTime::toInstant);
    }
}
