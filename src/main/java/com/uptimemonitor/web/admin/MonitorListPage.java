package com.uptimemonitor.web.admin;

import com.uptimemonitor.auth.Session;
import com.uptimemonitor.monitor.Monitor;
import com.uptimemonitor.web.html.Html;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Creates the HTML of the list of monitors. */
final class MonitorListPage {

    private MonitorListPage() {
    }

    static String render(List<Monitor> monitors, Set<Long> paused, Session session) {
        String content = monitors.isEmpty()
                ? "<p>There are no monitors yet.</p>"
                : "<ul class=\"admin-list\">\n" + monitors.stream()
                        .map(monitor -> row(monitor, paused.contains(monitor.id()), session))
                        .collect(Collectors.joining("\n")) + "\n</ul>";
        return AdminPage.render("Monitors", session, """
                <h1>Monitors</h1>
                <p><a class="button" href="/admin/monitors/new">Add monitor</a></p>
                %s""".formatted(content));
    }

    private static String row(Monitor monitor, boolean paused, Session session) {
        String name = Html.escape(monitor.name());
        return """
                <li>
                <h2>%s</h2>
                <p class="target">%s</p>
                <p class="details">%sEvery %d s, timeout %d s, alert after %d failed</p>
                <div class="actions">
                <a href="/admin/monitors/%d/edit">Edit%s</a>
                <form method="post" action="/admin/monitors/%d/%s">%s<button class="button-plain" type="submit">%s%s</button></form>
                <a class="danger" href="/admin/monitors/%d/delete">Delete%s</a>
                </div>
                </li>""".formatted(
                name,
                Html.escape(monitor.url().toString()),
                paused ? "<strong>Paused.</strong> " : "",
                monitor.interval().toSeconds(),
                monitor.timeout().toSeconds(),
                monitor.failureThreshold(),
                monitor.id(),
                hidden(name),
                monitor.id(),
                paused ? "resume" : "pause",
                AdminPage.csrfField(session),
                paused ? "Resume" : "Pause",
                hidden(name),
                monitor.id(),
                hidden(name));
    }

    /** Tells screen readers which monitor a repeated link or button belongs to. */
    private static String hidden(String escapedName) {
        return "<span class=\"visually-hidden\"> " + escapedName + "</span>";
    }
}
