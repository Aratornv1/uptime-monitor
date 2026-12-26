package com.uptimemonitor.check;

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

/** Reads and writes check results. The caller provides the connection and controls the transaction. */
public final class CheckRepository {

    public void insert(Connection connection, long monitorId, CheckResult result) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO checks (monitor_id, checked_at, success, status_code, response_time_ms, error)
                VALUES (?, ?, ?, ?, ?, ?)
                """)) {
            statement.setLong(1, monitorId);
            statement.setObject(2, result.checkedAt().atOffset(ZoneOffset.UTC));
            statement.setBoolean(3, result.success());
            statement.setObject(4, result.statusCode().isPresent() ? result.statusCode().getAsInt() : null);
            statement.setObject(5, result.responseTime().map(time -> Math.toIntExact(time.toMillis())).orElse(null));
            statement.setString(6, result.error().map(CheckError::name).orElse(null));
            statement.executeUpdate();
        }
    }

    /** Returns the results since the given time, from the oldest to the newest. */
    public List<CheckResult> findSince(Connection connection, long monitorId, Instant since) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT checked_at, status_code, response_time_ms, error
                FROM checks
                WHERE monitor_id = ? AND checked_at >= ?
                ORDER BY checked_at, id
                """)) {
            statement.setLong(1, monitorId);
            statement.setObject(2, since.atOffset(ZoneOffset.UTC));
            try (ResultSet rows = statement.executeQuery()) {
                List<CheckResult> results = new ArrayList<>();
                while (rows.next()) {
                    results.add(CheckRows.read(rows));
                }
                return results;
            }
        }
    }

    /** Returns the time of the oldest check among the latest {@code count} checks. */
    public Optional<Instant> findOldestOfLatest(Connection connection, long monitorId, int count) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT min(checked_at) AS oldest
                FROM (
                    SELECT checked_at
                    FROM checks
                    WHERE monitor_id = ?
                    ORDER BY checked_at DESC
                    LIMIT ?
                ) AS latest
                """)) {
            statement.setLong(1, monitorId);
            statement.setInt(2, count);
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return Optional.ofNullable(rows.getObject("oldest", OffsetDateTime.class)).map(OffsetDateTime::toInstant);
            }
        }
    }
}
