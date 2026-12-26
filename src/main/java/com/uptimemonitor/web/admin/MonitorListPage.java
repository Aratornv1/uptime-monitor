package com.uptimemonitor.web.admin;

import com.uptimemonitor.auth.Session;
import com.uptimemonitor.monitor.Monitor;
import com.uptimemonitor.web.html.Html;
import java.util.List;
import java.util.stream.Collectors;

/** Creates the HTML of the list of monitors. */
final class MonitorListPage {

    private MonitorListPage() {
    }

    static String render(List<Monitor> monitors, Session session) {
        String content = monitors.isEmpty()
                ? "<p>There are no monitors yet.</p>"
                : "<ul class=\"admin-list\">\n"
                        + monitors.stream().map(MonitorListPage::row).collect(Collectors.joining("\n")) + "\n</ul>";
        return AdminPage.render("Monitors", session, """
                <h1>Monitors</h1>
                <p><a class="button" href="/admin/monitors/new">Add monitor</a></p>
                %s""".formatted(content));
    }

    private static String row(Monitor monitor) {
        return """
                <li>
                <h2>%s</h2>
                <p class="target">%s</p>
                <p class="details">Every %d s, timeout %d s, alert after %d failed</p>
                <p class="actions"><a href="/admin/monitors/%d/edit">Edit<span class="visually-hidden"> %s</span></a></p>
                </li>""".formatted(
                Html.escape(monitor.name()),
                Html.escape(monitor.url().toString()),
                monitor.interval().toSeconds(),
                monitor.timeout().toSeconds(),
                monitor.failureThreshold(),
                monitor.id(),
                Html.escape(monitor.name()));
    }
}
