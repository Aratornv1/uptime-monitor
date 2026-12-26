package com.uptimemonitor.web.admin;

import com.uptimemonitor.auth.Session;
import com.uptimemonitor.check.CheckResult;
import com.uptimemonitor.check.FailureText;
import com.uptimemonitor.status.FailedCheck;
import com.uptimemonitor.web.html.Html;
import com.uptimemonitor.web.html.Times;
import java.util.List;
import java.util.stream.Collectors;

/** Creates the HTML of the list of failed requests. */
final class FailureListPage {

    private FailureListPage() {
    }

    static String render(List<FailedCheck> failures, Session session) {
        String content = failures.isEmpty()
                ? "<p>No check has failed.</p>"
                : "<ul class=\"admin-list\">\n" + failures.stream()
                        .map(FailureListPage::row)
                        .collect(Collectors.joining("\n")) + "\n</ul>";
        return AdminPage.render("Failed checks", session, """
                <h1>Failed checks</h1>
                <p>The latest requests from this service that your sites did not answer successfully. All times are in UTC.</p>
                %s""".formatted(content));
    }

    private static String row(FailedCheck failure) {
        CheckResult result = failure.result();
        String time = result.responseTime()
                .map(response -> "Answered in " + response.toMillis() + " ms")
                .orElse("No answer, time limit " + failure.timeout().toSeconds() + " s");
        return """
                <li>
                <h2>%s</h2>
                <p class="failure">%s</p>
                <p class="target">GET %s</p>
                <p class="details">%s. %s%s</p>
                </li>""".formatted(
                Html.escape(failure.monitorName()),
                FailureText.of(result),
                Html.escape(failure.url().toString()),
                Times.brief(result.checkedAt()),
                time,
                failure.startedOutage() ? ". <strong>An outage started here.</strong>" : "");
    }
}
