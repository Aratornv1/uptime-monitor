package com.uptimemonitor.web.admin;

import com.uptimemonitor.auth.Session;
import com.uptimemonitor.db.Database;
import com.uptimemonitor.monitor.Monitor;
import com.uptimemonitor.monitor.MonitorRepository;
import com.uptimemonitor.monitor.MonitorSchedule;
import com.uptimemonitor.web.admin.MonitorFormValidator.Result;
import com.uptimemonitor.web.http.HttpException;
import com.uptimemonitor.web.http.Request;
import com.uptimemonitor.web.http.Response;
import java.util.Map;
import java.util.function.Consumer;

/** Shows, creates, and changes monitors. */
final class MonitorController {

    private static final String ADD_TITLE = "Add monitor";
    private static final String EDIT_TITLE = "Edit monitor";

    private final Database database;
    private final MonitorRepository monitors;
    private final MonitorFormValidator validator;
    private final MonitorSchedule schedule;

    MonitorController(Database database, MonitorRepository monitors, MonitorSchedule schedule,
            MonitorFormValidator validator) {
        this.database = database;
        this.monitors = monitors;
        this.schedule = schedule;
        this.validator = validator;
    }

    Response list(Request request, Session session) {
        return Response.html(200, database.withConnection(connection -> MonitorListPage.render(
                monitors.findAll(connection), schedule.findPausedIds(connection), session)));
    }

    Response showNewForm(Request request, Session session) {
        return Response.html(200, MonitorFormPage.render(
                ADD_TITLE, "/admin/monitors", MonitorForm.empty(), Map.of(), session));
    }

    Response create(Request request, Session session) {
        return save(request, session, Monitor.UNSAVED_ID, ADD_TITLE, "/admin/monitors",
                monitor -> database.withConnection(connection -> monitors.create(connection, monitor)));
    }

    Response showEditForm(Request request, Session session) {
        Monitor monitor = find(request.idParameter("id"));
        return Response.html(200, MonitorFormPage.render(
                EDIT_TITLE, "/admin/monitors/" + monitor.id(), MonitorForm.of(monitor), Map.of(), session));
    }

    Response update(Request request, Session session) {
        long id = find(request.idParameter("id")).id();
        return save(request, session, id, EDIT_TITLE, "/admin/monitors/" + id, monitor -> {
            if (!database.withConnection(connection -> monitors.update(connection, monitor))) {
                throw HttpException.notFound();
            }
        });
    }

    private Response save(Request request, Session session, long id, String title, String action,
            Consumer<Monitor> store) {
        MonitorForm form = MonitorForm.of(request.form());
        return switch (validator.validate(id, form)) {
            case Result.Valid(Monitor monitor) -> {
                store.accept(monitor);
                yield Response.redirect("/admin");
            }
            case Result.Invalid(Map<String, String> errors) ->
                    Response.html(422, MonitorFormPage.render(title, action, form, errors, session));
        };
    }

    private Monitor find(long id) {
        return database.withConnection(connection -> monitors.find(connection, id))
                .orElseThrow(HttpException::notFound);
    }
}
