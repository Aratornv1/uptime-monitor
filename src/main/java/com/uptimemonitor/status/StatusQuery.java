package com.uptimemonitor.status;

import com.uptimemonitor.check.DailyStatsRepository;
import com.uptimemonitor.check.DayStats;
import com.uptimemonitor.db.Database;
import com.uptimemonitor.monitor.MonitorStatus;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Loads the data of the status page. */
public final class StatusQuery {

    private final Database database;
    private final DailyStatsRepository dailyStats;

    public StatusQuery(Database database, DailyStatsRepository dailyStats) {
        this.database = database;
        this.dailyStats = dailyStats;
    }

    /** Returns all monitors by name, with their uptime since the given day. */
    public List<MonitorOverview> findAll(LocalDate firstDay) {
        return database.withConnection(connection ->
                readMonitors(connection, dailyStats.findSince(connection, firstDay)));
    }

    private static List<MonitorOverview> readMonitors(Connection connection, Map<Long, List<DayStats>> stats)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT m.id, m.name, m.status, m.paused, latest.checked_at
                FROM monitors m
                LEFT JOIN LATERAL (
                    SELECT checked_at FROM checks WHERE monitor_id = m.id ORDER BY checked_at DESC LIMIT 1
                ) AS latest ON true
                ORDER BY m.name, m.id
                """);
                ResultSet rows = statement.executeQuery()) {
            List<MonitorOverview> monitors = new ArrayList<>();
            while (rows.next()) {
                long id = rows.getLong("id");
                monitors.add(new MonitorOverview(
                        id,
                        rows.getString("name"),
                        MonitorStatus.valueOf(rows.getString("status")),
                        rows.getBoolean("paused"),
                        Optional.ofNullable(rows.getObject("checked_at", OffsetDateTime.class))
                                .map(OffsetDateTime::toInstant),
                        new Uptime(stats.getOrDefault(id, List.of()))));
            }
            return monitors;
        }
    }
}
