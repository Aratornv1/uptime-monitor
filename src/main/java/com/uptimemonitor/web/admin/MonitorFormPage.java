package com.uptimemonitor.web.admin;

import com.uptimemonitor.auth.Session;
import com.uptimemonitor.monitor.Monitor;
import java.util.Map;

/** Creates the HTML of the form that adds or edits a monitor. */
final class MonitorFormPage {

    private MonitorFormPage() {
    }

    /**
     * @param title "Add monitor" or "Edit monitor"
     * @param action the address that receives the form
     * @param errors messages by field name; empty when the form is shown for the first time
     */
    static String render(String title, String action, MonitorForm form, Map<String, String> errors,
            Session session) {
        String summary = errors.isEmpty() ? "" : "<p class=\"field-error\" role=\"alert\">Correct the marked fields.</p>";
        String fields = String.join("\n",
                field(MonitorForm.NAME, "Name", form.name(),
                        "type=\"text\" maxlength=\"" + Monitor.MAX_NAME_LENGTH + "\"",
                        "Visitors see this name on the status page.", errors),
                field(MonitorForm.URL, "Address", form.url(),
                        "type=\"url\" maxlength=\"" + Monitor.MAX_URL_LENGTH + "\"",
                        "Visitors never see the address.", errors),
                field(MonitorForm.INTERVAL, "Check every, seconds", form.interval(),
                        number(Monitor.MIN_INTERVAL.toSeconds(), Monitor.MAX_INTERVAL.toSeconds()), "", errors),
                field(MonitorForm.TIMEOUT, "Timeout, seconds", form.timeout(),
                        number(Monitor.MIN_TIMEOUT.toSeconds(), Monitor.MAX_TIMEOUT.toSeconds()), "", errors),
                field(MonitorForm.THRESHOLD, "Failed checks before an alert", form.failureThreshold(),
                        number(Monitor.MIN_FAILURE_THRESHOLD, Monitor.MAX_FAILURE_THRESHOLD), "", errors));
        return AdminPage.render(title, session, """
                <h1>%s</h1>
                %s
                <form class="form" method="post" action="%s">
                %s
                %s
                <button class="button" type="submit">Save monitor</button>
                <a class="cancel" href="/admin">Cancel</a>
                </form>""".formatted(title, summary, action, AdminPage.csrfField(session), fields));
    }

    private static String number(long min, long max) {
        return "type=\"number\" inputmode=\"numeric\" min=\"" + min + "\" max=\"" + max + "\"";
    }

    private static String field(String name, String label, String value, String attributes, String hint,
            Map<String, String> errors) {
        return new FormField(name, label, value, attributes, hint, errors.getOrDefault(name, "")).render();
    }
}
