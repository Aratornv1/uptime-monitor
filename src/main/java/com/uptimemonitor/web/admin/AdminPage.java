package com.uptimemonitor.web.admin;

import com.uptimemonitor.auth.Session;
import com.uptimemonitor.web.html.Page;

/** The frame of all admin pages: navigation and the logout button. */
final class AdminPage {

    private AdminPage() {
    }

    static String render(String title, Session session, String main) {
        String navigation = """
                <nav aria-label="Admin">
                <a href="/admin">Monitors</a>
                <a href="/admin/failures">Failed checks</a>
                <form method="post" action="/logout">%s<button class="button-plain" type="submit">Log out</button></form>
                </nav>""".formatted(csrfField(session));
        return new Page(title, "admin.css", navigation, main).render();
    }

    /** Every form in the admin area must contain this field. */
    static String csrfField(Session session) {
        return "<input type=\"hidden\" name=\"" + AdminGuard.CSRF_FIELD + "\" value=\"" + session.csrfToken() + "\">";
    }
}
