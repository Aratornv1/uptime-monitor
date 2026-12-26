package com.uptimemonitor.incident;

import com.uptimemonitor.alert.AlertKind;
import com.uptimemonitor.alert.AlertRepository;
import com.uptimemonitor.check.CheckRepository;
import com.uptimemonitor.check.CheckResult;
import com.uptimemonitor.check.ResultListener;
import com.uptimemonitor.db.Database;
import com.uptimemonitor.incident.Transition.IncidentAction;
import com.uptimemonitor.monitor.Monitor;
import com.uptimemonitor.monitor.MonitorStateRepository;
import com.uptimemonitor.monitor.MonitorStateRepository.LockedMonitor;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Optional;
import java.util.OptionalLong;

/** Saves a check result together with everything it changes: the status, the incident, and the alert. */
public final class ResultRecorder implements ResultListener {

    private static final Logger LOG = System.getLogger(ResultRecorder.class.getName());

    private final Database database;
    private final MonitorStateRepository states;
    private final CheckRepository checks;
    private final IncidentRepository incidents;
    private final AlertRepository alerts;

    public ResultRecorder(Database database, MonitorStateRepository states, CheckRepository checks,
            IncidentRepository incidents, AlertRepository alerts) {
        this.database = database;
        this.states = states;
        this.checks = checks;
        this.incidents = incidents;
        this.alerts = alerts;
    }

    @Override
    public void onResult(Monitor monitor, CheckResult result) {
        IncidentAction action = database.inTransaction(connection -> record(connection, monitor.id(), result));

        // The message is written only after the transaction is saved.
        switch (action) {
            case OPEN -> LOG.log(Level.WARNING, "Monitor " + monitor.id() + " is down: " + result.error().orElseThrow());
            case CLOSE -> LOG.log(Level.INFO, "Monitor " + monitor.id() + " is up again");
            case NONE -> { }
        }
    }

    private IncidentAction record(Connection connection, long monitorId, CheckResult result) throws SQLException {
        // The lock makes parallel results of the same monitor wait for each other.
        Optional<LockedMonitor> locked = states.lock(connection, monitorId);
        if (locked.isEmpty()) {
            return IncidentAction.NONE; // The admin deleted the monitor during the check.
        }

        checks.insert(connection, monitorId, result);
        Transition transition =
                StatusRules.apply(locked.get().state(), result.success(), locked.get().failureThreshold());
        states.update(connection, monitorId, transition.state());

        switch (transition.action()) {
            case OPEN -> openIncident(connection, monitorId, result, transition.state().consecutiveFailures());
            case CLOSE -> closeIncident(connection, monitorId, result);
            case NONE -> { }
        }
        return transition.action();
    }

    private void openIncident(Connection connection, long monitorId, CheckResult result, int failures)
            throws SQLException {
        // The downtime started with the first failed check, not with the one that opened the incident.
        Instant startedAt = checks.findOldestOfLatest(connection, monitorId, failures).orElse(result.checkedAt());
        long id = incidents.open(connection, monitorId, startedAt, result.error().orElseThrow());
        alerts.queue(connection, id, AlertKind.DOWN);
    }

    private void closeIncident(Connection connection, long monitorId, CheckResult result) throws SQLException {
        OptionalLong id = incidents.closeOpen(connection, monitorId, result.checkedAt());
        if (id.isPresent()) {
            alerts.queue(connection, id.getAsLong(), AlertKind.RECOVERED);
        }
    }
}
