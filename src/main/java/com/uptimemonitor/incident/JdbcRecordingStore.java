package com.uptimemonitor.incident;

import com.uptimemonitor.alert.AlertKind;
import com.uptimemonitor.alert.AlertRepository;
import com.uptimemonitor.check.CheckError;
import com.uptimemonitor.check.CheckHistory;
import com.uptimemonitor.check.CheckRepository;
import com.uptimemonitor.check.CheckResult;
import com.uptimemonitor.check.DailyStatsRepository;
import com.uptimemonitor.db.Database;
import com.uptimemonitor.db.DatabaseException;
import com.uptimemonitor.monitor.LockedMonitor;
import com.uptimemonitor.monitor.MonitorState;
import com.uptimemonitor.monitor.MonitorStateRepository;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.function.Function;

/** Records results in the database. */
public final class JdbcRecordingStore implements RecordingStore {

    private final Database database;
    private final MonitorStateRepository states = new MonitorStateRepository();
    private final CheckHistory history;
    private final IncidentRepository incidents = new IncidentRepository();
    private final AlertRepository alerts = new AlertRepository();

    public JdbcRecordingStore(Database database, DailyStatsRepository dailyStats) {
        this.database = database;
        this.history = new CheckHistory(new CheckRepository(), dailyStats);
    }

    @Override
    public <T> T inTransaction(Function<Recording, T> work) {
        return database.inTransaction(connection -> work.apply(new Transaction(connection)));
    }

    /** A statement of the repositories. */
    @FunctionalInterface
    private interface Statement<T> {
        T run() throws SQLException;
    }

    private static <T> T run(Statement<T> statement) {
        try {
            return statement.run();
        } catch (SQLException e) {
            throw new DatabaseException("Database operation failed: " + e.getMessage(), e);
        }
    }

    private final class Transaction implements Recording {

        private final Connection connection;

        Transaction(Connection connection) {
            this.connection = connection;
        }

        @Override
        public Optional<LockedMonitor> lockMonitor(long monitorId) {
            return run(() -> states.lock(connection, monitorId));
        }

        @Override
        public void saveCheck(long monitorId, CheckResult result) {
            run(() -> {
                history.save(connection, monitorId, result);
                return null;
            });
        }

        @Override
        public void updateMonitor(long monitorId, MonitorState state) {
            run(() -> {
                states.update(connection, monitorId, state);
                return null;
            });
        }

        @Override
        public Instant startOfFailures(long monitorId, int failures, CheckResult last) {
            return run(() -> history.startOfFailures(connection, monitorId, failures, last));
        }

        @Override
        public long openIncident(long monitorId, Instant startedAt, CheckError cause) {
            return run(() -> incidents.open(connection, monitorId, startedAt, cause));
        }

        @Override
        public OptionalLong closeIncident(long monitorId, Instant resolvedAt) {
            return run(() -> incidents.closeOpen(connection, monitorId, resolvedAt));
        }

        @Override
        public void queueAlert(long incidentId, AlertKind kind) {
            run(() -> {
                alerts.queue(connection, incidentId, kind);
                return null;
            });
        }
    }
}
