package com.uptimemonitor.web.status;

import com.uptimemonitor.check.DayStats;
import com.uptimemonitor.status.Uptime;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;

/** Draws one bar for each day. The red part grows with the share of failed checks. */
final class UptimeBars {

    private static final int STEP = 10;
    private static final int BAR_WIDTH = 7;
    private static final int HEIGHT = 40;
    private static final int NO_DATA_HEIGHT = 6;

    /** Separates the two parts for visitors who cannot tell red from green. */
    private static final int GAP = 3;

    /** Even one failed check must be visible. */
    private static final int MIN_FAILED_HEIGHT = 8;

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);

    private UptimeBars() {
    }

    static String render(Uptime uptime, LocalDate firstDay, LocalDate lastDay) {
        StringBuilder bars = new StringBuilder();
        int x = 0;
        for (LocalDate day = firstDay; !day.isAfter(lastDay); day = day.plusDays(1)) {
            bars.append(bar(x, day, uptime.on(day)));
            x += STEP;
        }
        return "<svg class=\"days\" viewBox=\"0 0 " + (x - STEP + BAR_WIDTH) + " " + HEIGHT
                + "\" preserveAspectRatio=\"none\" role=\"img\" aria-label=\"" + describe(uptime) + "\">" + bars + "</svg>";
    }

    private static String bar(int x, LocalDate day, Optional<DayStats> stats) {
        if (stats.isEmpty()) {
            return group(day, "no data", rect("no-data", x, HEIGHT - NO_DATA_HEIGHT, NO_DATA_HEIGHT));
        }
        DayStats values = stats.get();
        String label = Uptime.percent(values.successful(), values.total()).toPlainString() + "%";
        if (values.failed() == 0) {
            return group(day, label, rect("ok", x, 0, HEIGHT));
        }
        int failed = Math.max(MIN_FAILED_HEIGHT, Math.toIntExact((long) HEIGHT * values.failed() / values.total()));
        return group(day, label, rect("ok", x, 0, Math.max(0, HEIGHT - failed - GAP)) + rect("failed", x, HEIGHT - failed, failed));
    }

    private static String group(LocalDate day, String label, String shapes) {
        return "<g><title>" + DAY.format(day) + ": " + label + "</title>" + shapes + "</g>";
    }

    private static String rect(String type, int x, int y, int height) {
        return "<rect class=\"" + type + "\" x=\"" + x + "\" y=\"" + y + "\" width=\"" + BAR_WIDTH
                + "\" height=\"" + height + "\"/>";
    }

    private static String describe(Uptime uptime) {
        long daysWithFailures = uptime.days().stream().filter(day -> day.failed() > 0).count();
        return uptime.percent().isEmpty()
                ? "No checks in this period"
                : "Days with failed checks: " + daysWithFailures + " of " + uptime.days().size();
    }
}
