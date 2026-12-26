package com.uptimemonitor.web.admin;

import com.uptimemonitor.auth.Session;
import com.uptimemonitor.monitor.Monitor;
import com.uptimemonitor.web.html.Html;

/** Asks the admin to confirm that a monitor must be removed. */
final class DeletePage {

    private DeletePage() {
    }

    static String render(Monitor monitor, Session session) {
        return AdminPage.render("Delete monitor", session, """
                <h1>Delete this monitor?</h1>
                <p><strong class="target">%s</strong><br><span class="target">%s</span></p>
                <p>Its checks, incidents, and alerts are deleted too. This cannot be undone.</p>
                <form class="form" method="post" action="/admin/monitors/%d/delete">
                %s
                <button class="button button-danger" type="submit">Delete monitor</button>
                <a class="cancel" href="/admin">Keep it</a>
                </form>""".formatted(
                Html.escape(monitor.name()),
                Html.escape(monitor.url().toString()),
                monitor.id(),
                AdminPage.csrfField(session)));
    }
}
