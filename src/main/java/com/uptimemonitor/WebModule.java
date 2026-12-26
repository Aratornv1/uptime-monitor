package com.uptimemonitor;

import com.uptimemonitor.check.DailyStatsRepository;
import com.uptimemonitor.check.ResponseTimes;
import com.uptimemonitor.config.Config;
import com.uptimemonitor.db.Database;
import com.uptimemonitor.incident.IncidentRepository;
import com.uptimemonitor.monitor.JdbcMonitorService;
import com.uptimemonitor.net.TargetPolicy;
import com.uptimemonitor.status.DetailsQuery;
import com.uptimemonitor.status.FailureQuery;
import com.uptimemonitor.status.StatusQuery;
import com.uptimemonitor.web.HealthRoutes;
import com.uptimemonitor.web.PublicRoutes;
import com.uptimemonitor.web.Website;
import com.uptimemonitor.web.admin.AdminRoutes;
import com.uptimemonitor.web.http.BehindProxy;
import com.uptimemonitor.web.http.Handler;
import com.uptimemonitor.web.http.WebServer;
import java.time.Clock;

/** Connects the parts of the website and starts the server. */
final class WebModule {

    private WebModule() {
    }

    static WebServer start(Config config, Database database, DailyStatsRepository dailyStats, TargetPolicy policy) {
        Clock clock = Clock.systemUTC();
        Handler website = Website.create(
                new HealthRoutes(database::isAvailable),
                new PublicRoutes(new StatusQuery(database, dailyStats),
                        new DetailsQuery(database, new ResponseTimes(), new IncidentRepository()), clock),
                new AdminRoutes(config.admin(), clock, new JdbcMonitorService(database),
                        new FailureQuery(database), policy));
        return WebServer.start(config.web().host(), config.web().port(),
                config.web().behindProxy() ? new BehindProxy(website) : website);
    }
}
