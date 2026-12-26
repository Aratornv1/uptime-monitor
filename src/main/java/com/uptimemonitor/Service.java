package com.uptimemonitor;

import com.uptimemonitor.alert.AlertRepository;
import com.uptimemonitor.check.CheckRepository;
import com.uptimemonitor.check.CheckRuntime;
import com.uptimemonitor.check.DueMonitors;
import com.uptimemonitor.config.Config;
import com.uptimemonitor.db.Database;
import com.uptimemonitor.db.MigrationRunner;
import com.uptimemonitor.incident.IncidentRepository;
import com.uptimemonitor.incident.ResultRecorder;
import com.uptimemonitor.monitor.MonitorSchedule;
import com.uptimemonitor.monitor.MonitorStateRepository;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;

/** Creates the parts of the service and connects them. Other classes receive what they need. */
final class Service {

    private static final Logger LOG = System.getLogger(Service.class.getName());

    private Service() {
    }

    static void start(Config config) {
        Database database = Database.open(config);
        new MigrationRunner(database).run();

        MonitorSchedule schedule = new MonitorSchedule();
        DueMonitors dueMonitors =
                limit -> database.withConnection(connection -> schedule.claimDue(connection, limit));
        ResultRecorder recorder = new ResultRecorder(database, new MonitorStateRepository(),
                new CheckRepository(), new IncidentRepository(), new AlertRepository());

        CheckRuntime.start(dueMonitors, recorder, database::close);
        LOG.log(Level.INFO, "The service is running. Press Ctrl+C to stop.");
    }
}
