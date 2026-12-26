package com.uptimemonitor.web.admin;

import com.uptimemonitor.status.FailureQuery;
import com.uptimemonitor.auth.Authenticator;
import com.uptimemonitor.auth.LoginLimiter;
import com.uptimemonitor.auth.SessionStore;
import com.uptimemonitor.config.AdminConfig;
import com.uptimemonitor.db.Database;
import com.uptimemonitor.monitor.MonitorRepository;
import com.uptimemonitor.monitor.MonitorSchedule;
import com.uptimemonitor.net.TargetPolicy;
import com.uptimemonitor.web.http.Router;
import com.uptimemonitor.web.http.Routes;
import java.time.Clock;

/** The addresses of the login and the admin area. */
public final class AdminRoutes implements Routes {

    private final AdminGuard guard;
    private final LoginController login;
    private final MonitorController controller;
    private final LifecycleController lifecycle;
    private final FailureController failures;

    public AdminRoutes(AdminConfig config, Clock clock, Database database, MonitorRepository monitors,
            TargetPolicy policy) {
        SessionStore sessions = new SessionStore(clock);
        SessionCookie cookie = new SessionCookie(config.secureCookie());
        this.guard = new AdminGuard(sessions, cookie);
        this.login = new LoginController(
                new Authenticator(config.passwordHash(), new LoginLimiter(clock), sessions), sessions, cookie);
        MonitorSchedule schedule = new MonitorSchedule();
        this.controller = new MonitorController(database, monitors, schedule, new MonitorFormValidator(policy));
        this.lifecycle = new LifecycleController(database, monitors, schedule);
        this.failures = new FailureController(new FailureQuery(database));
    }

    @Override
    public void addTo(Router router) {
        router.get("/login", login::showForm)
                .post("/login", login::logIn)
                .post("/logout", guard.protect(login::logOut))
                .get("/admin", guard.protect(controller::list))
                .get("/admin/failures", guard.protect(failures::list))
                .get("/admin/monitors/new", guard.protect(controller::showNewForm))
                .post("/admin/monitors", guard.protect(controller::create))
                .get("/admin/monitors/{id}/edit", guard.protect(controller::showEditForm))
                .post("/admin/monitors/{id}", guard.protect(controller::update))
                .post("/admin/monitors/{id}/pause", guard.protect(lifecycle::pause))
                .post("/admin/monitors/{id}/resume", guard.protect(lifecycle::resume))
                .get("/admin/monitors/{id}/delete", guard.protect(lifecycle::confirmDelete))
                .post("/admin/monitors/{id}/delete", guard.protect(lifecycle::delete));
    }
}
