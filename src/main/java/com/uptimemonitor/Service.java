package com.uptimemonitor;

import com.uptimemonitor.alert.AlertRepository;
import com.uptimemonitor.alert.AlertSender;
import com.uptimemonitor.alert.LogSender;
import com.uptimemonitor.alert.Notifier;
import com.uptimemonitor.alert.Outbox;
import com.uptimemonitor.alert.TelegramSender;
import com.uptimemonitor.check.CheckHistory;
import com.uptimemonitor.check.CheckRepository;
import com.uptimemonitor.check.CheckRuntime;
import com.uptimemonitor.check.DailyStatsRepository;
import com.uptimemonitor.check.DueMonitors;
import com.uptimemonitor.check.FailureLog;
import com.uptimemonitor.check.ResponseTimes;
import com.uptimemonitor.config.Config;
import com.uptimemonitor.db.Database;
import com.uptimemonitor.db.MigrationRunner;
import com.uptimemonitor.incident.IncidentRepository;
import com.uptimemonitor.incident.ResultRecorder;
import com.uptimemonitor.monitor.MonitorRepository;
import com.uptimemonitor.monitor.MonitorSchedule;
import com.uptimemonitor.monitor.MonitorStateRepository;
import com.uptimemonitor.maintenance.CheckCleanup;
import com.uptimemonitor.net.PublicOnlyPolicy;
import com.uptimemonitor.net.TargetPolicy;
import com.uptimemonitor.runtime.PeriodicTask;
import com.uptimemonitor.status.DetailsQuery;
import com.uptimemonitor.status.StatusQuery;
import com.uptimemonitor.web.HealthRoutes;
import com.uptimemonitor.web.PublicRoutes;
import com.uptimemonitor.web.Website;
import com.uptimemonitor.web.admin.AdminRoutes;
import com.uptimemonitor.web.http.BehindProxy;
import com.uptimemonitor.web.http.Handler;
import com.uptimemonitor.web.http.WebServer;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.net.InetAddress;
import java.time.Clock;
import java.time.Duration;

/** Creates the parts of the service and connects them. Other classes receive what they need. */
final class Service {

    private static final Logger LOG = System.getLogger(Service.class.getName());

    private Service() {
    }

    static void start(Config config) {
        Database database = Database.open(config.database());
        new MigrationRunner(database).run();

        DailyStatsRepository dailyStats = new DailyStatsRepository();
        MonitorSchedule schedule = new MonitorSchedule();
        DueMonitors dueMonitors =
                limit -> database.withConnection(connection -> schedule.claimDue(connection, limit));
        ResultRecorder recorder = new ResultRecorder(database, new MonitorStateRepository(),
                new CheckHistory(new CheckRepository(), dailyStats), new IncidentRepository(), new AlertRepository());

        TargetPolicy policy = config.checks().allowPrivateTargets()
                ? TargetPolicy.ALLOW_ALL
                : new PublicOnlyPolicy(InetAddress::getAllByName);

        WebServer web = WebServer.start(config.web().host(), config.web().port(),
                createWebsite(config, database, dailyStats, policy));
        AlertSender sender = createSender(config);
        Notifier notifier = new Notifier(database, new Outbox(), sender);
        PeriodicTask alerts = PeriodicTask.start("notifier", Duration.ZERO, Duration.ofSeconds(5), notifier::sendDue);
        CheckCleanup cleanup = new CheckCleanup(database, Clock.systemUTC());
        PeriodicTask dailyCleanup =
                PeriodicTask.start("cleanup", Duration.ofMinutes(1), Duration.ofDays(1), cleanup::run);
        CheckRuntime.start(dueMonitors, new FailureLog(recorder), policy,
                web::close, alerts::close, () -> close(sender), dailyCleanup::close, database::close);
        LOG.log(Level.INFO, "The service is running on http://" + config.web().host() + ":" + web.port());
    }

    /** Some senders hold network connections. */
    private static void close(AlertSender sender) {
        if (sender instanceof TelegramSender telegram) {
            telegram.close();
        }
    }

    private static Handler createWebsite(Config config, Database database, DailyStatsRepository dailyStats,
            TargetPolicy policy) {
        Clock clock = Clock.systemUTC();
        Handler website = Website.create(
                new HealthRoutes(database::isAvailable),
                new PublicRoutes(new StatusQuery(database, dailyStats),
                        new DetailsQuery(database, new ResponseTimes(), new IncidentRepository()), clock),
                new AdminRoutes(config.admin(), clock, database, new MonitorRepository(), policy));
        return config.web().behindProxy() ? new BehindProxy(website) : website;
    }

    private static AlertSender createSender(Config config) {
        return config.telegram()
                .<AlertSender>map(telegram ->
                        new TelegramSender(TelegramSender.TELEGRAM, telegram.token(), telegram.chatId()))
                .orElseGet(LogSender::new);
    }
}
