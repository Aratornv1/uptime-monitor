package com.uptimemonitor.web.status;

import com.uptimemonitor.web.html.Times;
import com.uptimemonitor.check.TimeBucket;
import com.uptimemonitor.status.DetailsQuery;
import com.uptimemonitor.status.MonitorDetails;
import com.uptimemonitor.web.html.Html;
import com.uptimemonitor.web.html.Page;
import java.util.stream.Collectors;

/** Creates the HTML of the page of one monitor. */
final class DetailsPage {

    private DetailsPage() {
    }

    static String render(MonitorDetails monitor) {
        return Page.forVisitors(monitor.name(), """
                <p><a href="/">All sites</a></p>
                <h1 class="target">%s</h1>
                <p>%s</p>
                <h2>Response time, last 24 hours</h2>
                %s
                <h2>Recent incidents</h2>
                %s""".formatted(
                Html.escape(monitor.name()),
                StatusBadge.render(monitor.status(), monitor.paused()),
                responseTimes(monitor),
                IncidentList.render(monitor.incidents())));
    }

    private static String responseTimes(MonitorDetails monitor) {
        if (monitor.responseTimes().isEmpty()) {
            return "<p>There were no checks in the last 24 hours.</p>";
        }
        int count = Math.toIntExact(DetailsQuery.PERIOD.dividedBy(DetailsQuery.BUCKET));
        String rows = monitor.responseTimes().stream()
                .map(DetailsPage::row)
                .collect(Collectors.joining("\n"));
        return ResponseChart.render(monitor.responseTimes(), monitor.since(), DetailsQuery.BUCKET, count) + """

                <p class="note">Each point is the average of 30 minutes. Red marks show failed checks.</p>
                <details>
                <summary>Show the numbers</summary>
                <table>
                <thead><tr><th scope="col">From, UTC</th><th scope="col">Average</th><th scope="col">Failed</th></tr></thead>
                <tbody>
                %s
                </tbody>
                </table>
                </details>""".formatted(rows);
    }

    private static String row(TimeBucket bucket) {
        String average = bucket.averageMillis().isPresent() ? bucket.averageMillis().getAsInt() + " ms" : "none";
        return "<tr><td>" + Times.brief(bucket.start()) + "</td><td>" + average + "</td><td>" + bucket.failed()
                + " of " + bucket.total() + "</td></tr>";
    }
}
