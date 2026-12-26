package com.uptimemonitor.check;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Reads and writes the daily numbers of checks. The caller provides the connection and controls the transaction. */
public final class DailyStatsRepository {

    /** Counts one check. */
    public void add(Connection connection, long monitorId, LocalDate day, boolean success) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO daily_stats (monitor_id, day, total, successful)
                VALUES (?, ?, 1, ?)
                ON CONFLICT (monitor_id, day) DO UPDATE
                SET total = daily_stats.total + 1, successful = daily_stats.successful + excluded.successful
                """)) {
            statement.setLong(1, monitorId);
            statement.setObject(2, day);
            statement.setInt(3, success ? 1 : 0);
            statement.executeUpdate();
        }
    }

    /** Returns the numbers since the given day, grouped by monitor ID. Days without checks are missing. */
    public Map<Long, List<DayStats>> findSince(Connection connection, LocalDate firstDay) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT monitor_id, day, total, successful
                FROM daily_stats
                WHERE day >= ?
                ORDER BY monitor_id, day
                """)) {
            statement.setObject(1, firstDay);
            try (ResultSet rows = statement.executeQuery()) {
                Map<Long, List<DayStats>> stats = new HashMap<>();
                while (rows.next()) {
                    stats.computeIfAbsent(rows.getLong("monitor_id"), _ -> new ArrayList<>()).add(new DayStats(
                            rows.getObject("day", LocalDate.class), rows.getInt("total"), rows.getInt("successful")));
                }
                return stats;
            }
        }
    }
}
