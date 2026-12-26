package com.uptimemonitor.web.admin;

import com.uptimemonitor.auth.Session;
import com.uptimemonitor.monitor.Monitor;
import com.uptimemonitor.monitor.MonitorService;
import com.uptimemonitor.web.http.HttpException;
import com.uptimemonitor.web.http.Request;
import com.uptimemonitor.web.http.Response;

/** Stops, restarts, and removes monitors. */
final class LifecycleController {

    private final MonitorService monitors;

    LifecycleController(MonitorService monitors) {
        this.monitors = monitors;
    }

    Response pause(Request request, Session session) {
        long id = request.idParameter("id");
        return done(monitors.pause(id));
    }

    Response resume(Request request, Session session) {
        long id = request.idParameter("id");
        return done(monitors.resume(id));
    }

    /** Deleting cannot be undone, so it has its own page with a question. */
    Response confirmDelete(Request request, Session session) {
        long id = request.idParameter("id");
        Monitor monitor = monitors.find(id).orElseThrow(HttpException::notFound);
        return Response.html(200, DeletePage.render(monitor, session));
    }

    Response delete(Request request, Session session) {
        long id = request.idParameter("id");
        return done(monitors.delete(id));
    }

    private static Response done(boolean found) {
        if (!found) {
            throw HttpException.notFound();
        }
        return Response.redirect("/admin");
    }
}
