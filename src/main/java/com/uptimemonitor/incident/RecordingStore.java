package com.uptimemonitor.incident;

import com.uptimemonitor.alert.AlertKind;
import com.uptimemonitor.check.CheckError;
import com.uptimemonitor.check.CheckResult;
import com.uptimemonitor.monitor.LockedMonitor;
import com.uptimemonitor.monitor.MonitorState;
import java.time.Instant;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.function.Function;

/** The storage that the recording of a result needs. */
public interface RecordingStore {

    /** Runs the work in one transaction. If it throws, nothing is saved. */
    <T> T inTransaction(Function<Recording, T> work);

    /** What can be read and changed inside that transaction. */
    interface Recording {

        /** Locks the monitor until the transaction ends. Returns nothing if it does not exist. */
        Optional<LockedMonitor> lockMonitor(long monitorId);

        void saveCheck(long monitorId, CheckResult result);

        void updateMonitor(long monitorId, MonitorState state);

        /** The time of the first failure in a row of {@code failures} that ends with the given result. */
        Instant startOfFailures(long monitorId, int failures, CheckResult last);

        long openIncident(long monitorId, Instant startedAt, CheckError cause);

        /** Closes the open incident and returns its ID, or nothing if there is no open incident. */
        OptionalLong closeIncident(long monitorId, Instant resolvedAt);

        void queueAlert(long incidentId, AlertKind kind);
    }
}
