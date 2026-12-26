package com.uptimemonitor.alert;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/** Reads and writes the alert outbox. The caller provides the connection and controls the transaction. */
public final class AlertRepository {

    /** Adds an alert that must be sent. Call it in the transaction that changes the incident. */
    public void queue(Connection connection, long incidentId, AlertKind kind) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO alerts (incident_id, kind) VALUES (?, ?)")) {
            statement.setLong(1, incidentId);
            statement.setString(2, kind.name());
            statement.executeUpdate();
        }
    }
}
