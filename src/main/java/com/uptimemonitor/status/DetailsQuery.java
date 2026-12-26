package com.uptimemonitor.status;

import com.uptimemonitor.check.ResponseTimes;
import com.uptimemonitor.db.Database;
import com.uptimemonitor.incident.IncidentRepository;
import com.uptimemonitor.monitor.MonitorStatus;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/** Loads the data of the page of one monitor. */
public final class DetailsQuery {

    public static final Duration PERIOD = Duration.ofHours(24);
    public static final Duration BUCKET = Duration.ofMinutes(30);
    private static final int MAX_INCIDENTS = 10;

    private final Database database;
    private final ResponseTimes responseTimes;
    private final IncidentRepository incidents;

    public DetailsQuery(Database database, ResponseTimes responseTimes, IncidentRepository incidents) {
        this.database = database;
        this.responseTimes = responseTimes;
        this.incidents = incidents;
    }

    /** Returns nothing if the monitor does not exist. */
    public Optional<MonitorDetails> find(long id, Instant now) {
        return database.withConnection(connection -> read(connection, id, now.minus(PERIOD)));
    }

    private Optional<MonitorDetails> read(Connection connection, long id, Instant since) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT name, status, paused FROM monitors WHERE id = ?")) {
            statement.setLong(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return Optional.empty();
                }
                return Optional.of(new MonitorDetails(
                        rows.getString("name"),
                        MonitorStatus.valueOf(rows.getString("status")),
                        rows.getBoolean("paused"),
                        since,
                        responseTimes.find(connection, id, since, BUCKET),
                        incidents.findRecent(connection, id, MAX_INCIDENTS)));
            }
        }
    }
}
