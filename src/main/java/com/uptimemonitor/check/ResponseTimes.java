package com.uptimemonitor.check;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

/** Summarizes check results by periods of time. */
public final class ResponseTimes {

    /** Returns one bucket for each period that has checks, counted from {@code since}. */
    public List<TimeBucket> find(Connection connection, long monitorId, Instant since, Duration width)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT date_bin(make_interval(secs => ?), checked_at, ?) AS start,
                       round(avg(response_time_ms) FILTER (WHERE success))::int AS average_ms,
                       count(*) FILTER (WHERE NOT success) AS failed,
                       count(*) AS total
                FROM checks
                WHERE monitor_id = ? AND checked_at >= ?
                GROUP BY 1
                ORDER BY 1
                """)) {
            statement.setLong(1, width.toSeconds());
            statement.setObject(2, since.atOffset(ZoneOffset.UTC));
            statement.setLong(3, monitorId);
            statement.setObject(4, since.atOffset(ZoneOffset.UTC));
            try (ResultSet rows = statement.executeQuery()) {
                List<TimeBucket> buckets = new ArrayList<>();
                while (rows.next()) {
                    int average = rows.getInt("average_ms");
                    OptionalInt averageMillis = rows.wasNull() ? OptionalInt.empty() : OptionalInt.of(average);
                    buckets.add(new TimeBucket(rows.getObject("start", OffsetDateTime.class).toInstant(),
                            averageMillis, rows.getInt("failed"), rows.getInt("total")));
                }
                return buckets;
            }
        }
    }
}
