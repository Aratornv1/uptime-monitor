package com.uptimemonitor;

import com.uptimemonitor.check.CheckRuntime;
import com.uptimemonitor.check.DailyStatsRepository;
import com.uptimemonitor.check.DueMonitors;
import com.uptimemonitor.check.FailureLog;
import com.uptimemonitor.db.Database;
import com.uptimemonitor.incident.JdbcRecordingStore;
import com.uptimemonitor.incident.ResultRecorder;
import com.uptimemonitor.monitor.MonitorSchedule;
import com.uptimemonitor.net.TargetPolicy;

/** Connects the parts that check the sites and record the results. */
final class CheckModule {

    private CheckModule() {
    }

    static CheckRuntime start(Database database, DailyStatsRepository dailyStats, TargetPolicy policy) {
        MonitorSchedule schedule = new MonitorSchedule();
        DueMonitors dueMonitors =
                limit -> database.withConnection(connection -> schedule.claimDue(connection, limit));
        ResultRecorder recorder = new ResultRecorder(new JdbcRecordingStore(database, dailyStats));
        return CheckRuntime.start(dueMonitors, new FailureLog(recorder), policy);
    }
}
