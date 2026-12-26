package com.uptimemonitor.web.admin;

import com.uptimemonitor.auth.Session;
import com.uptimemonitor.db.Database;
import com.uptimemonitor.monitor.Monitor;
import com.uptimemonitor.monitor.MonitorRepository;
import com.uptimemonitor.monitor.MonitorSchedule;
import com.uptimemonitor.web.http.HttpException;
import com.uptimemonitor.web.http.Request;
import com.uptimemonitor.web.http.Response;

/** Stops, restarts, and removes monitors. */
final class LifecycleController {

    private final Database database;
    private final MonitorRepository monitors;
    private final MonitorSchedule schedule;

    LifecycleController(Database database, MonitorRepository monitors, MonitorSchedule schedule) {
        this.database = database;
        this.monitors = monitors;
        this.schedule = schedule;
    }

    Response pause(Request request, Session session) {
        long id = request.idParameter("id");
        return done(database.withConnection(connection -> schedule.pause(connection, id)));
    }

    Response resume(Request request, Session session) {
        long id = request.idParameter("id");
        return done(database.withConnection(connection -> schedule.resume(connection, id)));
    }

    /** Deleting cannot be undone, so it has its own page with a question. */
    Response confirmDelete(Request request, Session session) {
        long id = request.idParameter("id");
        Monitor monitor = database.withConnection(connection -> monitors.find(connection, id))
                .orElseThrow(HttpException::notFound);
        return Response.html(200, DeletePage.render(monitor, session));
    }

    Response delete(Request request, Session session) {
        long id = request.idParameter("id");
        return done(database.withConnection(connection -> monitors.delete(connection, id)));
    }

    private static Response done(boolean found) {
        if (!found) {
            throw HttpException.notFound();
        }
        return Response.redirect("/admin");
    }
}
