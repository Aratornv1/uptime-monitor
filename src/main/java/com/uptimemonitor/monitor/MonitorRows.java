package com.uptimemonitor.monitor;

import java.net.URI;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/** Converts rows of the {@code monitors} table to objects. */
final class MonitorRows {

    private MonitorRows() {
    }

    static List<Monitor> readAll(PreparedStatement statement) throws SQLException {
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
