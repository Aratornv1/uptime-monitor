package com.uptimemonitor.web.status;

import com.uptimemonitor.web.html.Times;
import com.uptimemonitor.incident.Incident;
import com.uptimemonitor.text.Durations;
import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;

/** Lists the latest periods of downtime. */
final class IncidentList {

    private IncidentList() {
    }

    static String render(List<Incident> incidents) {
        if (incidents.isEmpty()) {
            return "<p>No incidents have been recorded.</p>";
        }
        return "<ul class=\"incidents\">\n"
                + incidents.stream().map(IncidentList::item).collect(Collectors.joining("\n")) + "\n</ul>";
    }

    private static String item(Incident incident) {
        String length = incident.resolvedAt()
                .map(end -> "lasted " + Durations.format(Duration.between(incident.startedAt(), end)))
                .orElse("<strong class=\"ongoing\">ongoing</strong>");
        return "<li>" + Times.brief(incident.startedAt()) + " UTC, " + length + ". Reason: "
                + incident.cause().description() + ".</li>";
    }
}
