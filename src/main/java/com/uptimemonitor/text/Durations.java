package com.uptimemonitor.text;

import java.time.Duration;

/** Writes a length of time the way a person would say it. */
public final class Durations {

    private Durations() {
    }

    public static String format(Duration duration) {
        if (duration.toMinutes() < 1) {
            return duration.toSeconds() + " s";
        }
        if (duration.toHours() < 1) {
            return duration.toMinutes() + " min";
        }
        return duration.toHours() + " h " + duration.toMinutesPart() + " min";
    }
}
