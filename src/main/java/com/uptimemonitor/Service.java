package com.uptimemonitor;

import com.uptimemonitor.check.CheckRuntime;
import com.uptimemonitor.check.DailyStatsRepository;
import com.uptimemonitor.config.Config;
import com.uptimemonitor.db.Database;
import com.uptimemonitor.db.MigrationRunner;
import com.uptimemonitor.maintenance.CheckCleanup;
import com.uptimemonitor.net.PublicOnlyPolicy;
import com.uptimemonitor.net.TargetPolicy;
import com.uptimemonitor.runtime.PeriodicTask;
import com.uptimemonitor.runtime.Shutdown;
import com.uptimemonitor.web.http.WebServer;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.net.InetAddress;
import java.time.Clock;
import java.time.Duration;

/** Starts the modules of the service and closes them in the right order. */
final class Service {

    private static final Logger LOG = System.getLogger(Service.class.getName());

    private Service() {
    }

    static void start(Config config) {
        Database database = Database.open(config.database());
        new MigrationRunner(database).run();

        DailyStatsRepository dailyStats = new DailyStatsRepository();
        TargetPolicy policy = config.checks().allowPrivateTargets()
                ? TargetPolicy.ALLOW_ALL
                : new PublicOnlyPolicy(InetAddress::getAllByName);

        WebServer web = WebModule.start(config, database, dailyStats, policy);
        AutoCloseable alerts = AlertModule.start(config, database);
        CheckCleanup cleanup = new CheckCleanup(database, Clock.systemUTC());
        PeriodicTask dailyCleanup =
                PeriodicTask.start("cleanup", Duration.ofMinutes(1), Duration.ofDays(1), cleanup::run);
        CheckRuntime checks = CheckModule.start(database, dailyStats, policy);
        Shutdown.onExit(checks, web, alerts, dailyCleanup, database);
        LOG.log(Level.INFO, "The service is running on http://" + config.web().host() + ":" + web.port());
    }
}
