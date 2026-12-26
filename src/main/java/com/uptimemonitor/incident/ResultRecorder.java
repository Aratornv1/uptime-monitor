package com.uptimemonitor.incident;

import com.uptimemonitor.alert.AlertKind;
import com.uptimemonitor.check.CheckResult;
import com.uptimemonitor.check.ResultListener;
import com.uptimemonitor.incident.RecordingStore.Recording;
import com.uptimemonitor.incident.Transition.IncidentAction;
import com.uptimemonitor.monitor.LockedMonitor;
import com.uptimemonitor.monitor.Monitor;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.time.Instant;
import java.util.Optional;

/** Saves a check result together with everything it changes: the status, the incident, and the alert. */
public final class ResultRecorder implements ResultListener {

    private static final Logger LOG = System.getLogger(ResultRecorder.class.getName());

    private final RecordingStore store;

    public ResultRecorder(RecordingStore store) {
        this.store = store;
    }

    @Override
    public void onResult(Monitor monitor, CheckResult result) {
        IncidentAction action = store.inTransaction(recording -> record(recording, monitor.id(), result));

        // The message is written only after the transaction is saved.
        switch (action) {
            case OPEN -> LOG.log(Level.WARNING, "Monitor " + monitor.id() + " is down: " + result.error().orElseThrow());
            case CLOSE -> LOG.log(Level.INFO, "Monitor " + monitor.id() + " is up again");
            case NONE -> { }
        }
    }

    private static IncidentAction record(Recording recording, long monitorId, CheckResult result) {
        // The lock makes parallel results of the same monitor wait for each other.
        Optional<LockedMonitor> locked = recording.lockMonitor(monitorId);
        if (locked.isEmpty()) {
            return IncidentAction.NONE; // The admin deleted the monitor during the check.
        }

        recording.saveCheck(monitorId, result);
        Transition transition =
                StatusRules.apply(locked.get().state(), result.success(), locked.get().failureThreshold());
        recording.updateMonitor(monitorId, transition.state());

        switch (transition.action()) {
            case OPEN -> openIncident(recording, monitorId, result, transition.state().consecutiveFailures());
            case CLOSE -> closeIncident(recording, monitorId, result);
            case NONE -> { }
        }
        return transition.action();
    }

    private static void openIncident(Recording recording, long monitorId, CheckResult result, int failures) {
        // The downtime started with the first failed check, not with the one that opened the incident.
        Instant startedAt = recording.startOfFailures(monitorId, failures, result);
        long id = recording.openIncident(monitorId, startedAt, result.error().orElseThrow());
        recording.queueAlert(id, AlertKind.DOWN);
    }

    private static void closeIncident(Recording recording, long monitorId, CheckResult result) {
        recording.closeIncident(monitorId, result.checkedAt())
                .ifPresent(id -> recording.queueAlert(id, AlertKind.RECOVERED));
    }
}
