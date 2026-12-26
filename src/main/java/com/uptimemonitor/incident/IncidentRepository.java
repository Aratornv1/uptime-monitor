package com.uptimemonitor.incident;

import com.uptimemonitor.check.CheckError;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;

/** Reads and writes incidents. The caller provides the connection and controls the transaction. */
public final class IncidentRepository {

    /** Opens an incident and returns its ID. */
    public long open(Connection connection, long monitorId, Instant startedAt, CheckError cause) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO incidents (monitor_id, started_at, cause) VALUES (?, ?, ?) RETURNING id")) {
            statement.setLong(1, monitorId);
            statement.setObject(2, startedAt.atOffset(ZoneOffset.UTC));
            statement.setString(3, cause.name());
            return readId(statement).orElseThrow();
        }
    }

    /** Closes the open incident of the monitor and returns its ID, or nothing if there is no open incident. */
    public OptionalLong closeOpen(Connection connection, long monitorId, Instant resolvedAt) throws SQLException {
        // GREATEST protects the row if the computer clock was moved back during the incident.
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE incidents
                SET resolved_at = GREATEST(started_at, ?)
                WHERE monitor_id = ? AND resolved_at IS NULL
                RETURNING id
                """)) {
            statement.setObject(1, resolvedAt.atOffset(ZoneOffset.UTC));
            statement.setLong(2, monitorId);
            return readId(statement);
        }
    }

    /** Returns the latest incidents of the monitor, from the newest to the oldest. */
    public List<Incident> findRecent(Connection connection, long monitorId, int limit) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT id, monitor_id, started_at, resolved_at, cause
                FROM incidents
                WHERE monitor_id = ?
                ORDER BY started_at DESC, id DESC
                LIMIT ?
                """)) {
            statement.setLong(1, monitorId);
            statement.setInt(2, limit);
            try (ResultSet rows = statement.executeQuery()) {
                List<Incident> incidents = new ArrayList<>();
                while (rows.next()) {
                    incidents.add(new Incident(
                            rows.getLong("id"),
                            rows.getLong("monitor_id"),
                            rows.getObject("started_at", OffsetDateTime.class).toInstant(),
                            Optional.ofNullable(rows.getObject("resolved_at", OffsetDateTime.class))
                                    .map(OffsetDateTime::toInstant),
                            CheckError.valueOf(rows.getString("cause"))));
                }
                return incidents;
            }
        }
    }

    private static OptionalLong readId(PreparedStatement statement) throws SQLException {
        try (ResultSet rows = statement.executeQuery()) {
            return rows.next() ? OptionalLong.of(rows.getLong("id")) : OptionalLong.empty();
        }
    }
}
