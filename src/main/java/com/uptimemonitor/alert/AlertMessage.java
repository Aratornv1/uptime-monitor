package com.uptimemonitor.alert;

import java.time.Duration;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Writes the text of an alert. The address of the site is left out, like on the status page. */
final class AlertMessage {

    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm 'UTC'", Locale.ENGLISH).withZone(ZoneOffset.UTC);

    private AlertMessage() {
    }

    static String of(PendingAlert alert) {
        return switch (alert.kind()) {
            case DOWN -> alert.monitorName() + " is down\n"
                    + "Since: " + TIME.format(alert.startedAt()) + "\n"
                    + "Reason: " + alert.cause().name().toLowerCase(Locale.ROOT).replace('_', ' ');
            case RECOVERED -> alert.monitorName() + " is working again\n"
                    + alert.resolvedAt()
                            .map(end -> "Downtime: " + format(Duration.between(alert.startedAt(), end)))
                            .orElse("");
        };
    }

    private static String format(Duration duration) {
        if (duration.toMinutes() < 1) {
            return duration.toSeconds() + " s";
        }
        if (duration.toHours() < 1) {
            return duration.toMinutes() + " min";
        }
        return duration.toHours() + " h " + duration.toMinutesPart() + " min";
    }
}
