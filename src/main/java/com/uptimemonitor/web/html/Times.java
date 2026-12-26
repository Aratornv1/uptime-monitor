package com.uptimemonitor.web.html;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Formats times for visitors. All times are in UTC. */
public final class Times {

    private static final DateTimeFormatter FULL = formatter("d MMMM yyyy, HH:mm 'UTC'");
    private static final DateTimeFormatter SHORT = formatter("d MMM, HH:mm");

    private Times() {
    }

    public static String full(Instant time) {
        return element(time, FULL.format(time));
    }

    public static String brief(Instant time) {
        return element(time, SHORT.format(time));
    }

    private static String element(Instant time, String text) {
        return "<time datetime=\"" + time + "\">" + text + "</time>";
    }

    private static DateTimeFormatter formatter(String pattern) {
        return DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH).withZone(ZoneOffset.UTC);
    }
}
