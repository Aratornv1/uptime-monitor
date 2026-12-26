package com.uptimemonitor.status;

import com.uptimemonitor.check.CheckError;
import com.uptimemonitor.check.CheckResult;
import com.uptimemonitor.db.Database;
import java.net.URI;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/** Reads the latest failed checks of all monitors. */
public final class FailureQuery {

    private final Database database;

    public FailureQuery(Database database) {
        this.database = database;
    }

    /** Returns at most {@code limit} failed checks, the newest first. */
    public List<FailedCheck> findLatest(int limit) {
        return database.withConnection(connection -> read(connection, limit));
    }

    private static List<FailedCheck> read(Connection connection, int limit) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT m.name, m.url, m.timeout_seconds, c.checked_at, c.status_code, c.response_time_ms, c.error,
                       i.id IS NOT NULL AS started_outage
                FROM checks c
                JOIN monitors m ON m.id = c.monitor_id
                LEFT JOIN incidents i ON i.monitor_id = c.monitor_id AND i.started_at = c.checked_at
                WHERE NOT c.success
                ORDER BY c.checked_at DESC, c.id DESC
                LIMIT ?
                """)) {
            statement.setInt(1, limit);
            try (ResultSet rows = statement.executeQuery()) {
                List<FailedCheck> failures = new ArrayList<>();
                while (rows.next()) {
                    failures.add(new FailedCheck(
                            rows.getString("name"),
                            URI.create(rows.getString("url")),
                            Duration.ofSeconds(rows.getInt("timeout_seconds")),
                            result(rows),
                            rows.getBoolean("started_outage")));
                }
                return failures;
            }
        }
    }

    private static CheckResult result(ResultSet rows) throws SQLException {
        Integer statusCode = rows.getObject("status_code", Integer.class);
        Integer responseTime = rows.getObject("response_time_ms", Integer.class);
        return new CheckResult(
                rows.getObject("checked_at", OffsetDateTime.class).toInstant(),
                statusCode == null ? OptionalInt.empty() : OptionalInt.of(statusCode),
                Optional.ofNullable(responseTime).map(Duration::ofMillis),
                Optional.of(CheckError.valueOf(rows.getString("error"))));
    }
}
