package com.uptimemonitor.web.status;

import com.uptimemonitor.web.html.Times;
import com.uptimemonitor.check.TimeBucket;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Draws the response time as a line. A gap in the line means that there were no successful checks.
 * Failed checks are red marks under the line. The drawing stretches to the width of the page, so all
 * text is outside it.
 */
final class ResponseChart {

    private static final int STEP = 10;
    private static final int PLOT_HEIGHT = 160;
    private static final int FAILED_TOP = 168;
    private static final int HEIGHT = 178;

    private ResponseChart() {
    }

    /** @param count the number of periods between {@code since} and now */
    static String render(List<TimeBucket> buckets, Instant since, Duration width, int count) {
        int top = axisTop(buckets.stream().mapToInt(bucket -> bucket.averageMillis().orElse(0)).max().orElse(0));
        StringBuilder line = new StringBuilder();
        StringBuilder marks = new StringBuilder();
        long previous = -2;
        for (TimeBucket bucket : buckets) {
            // A partly filled period at the end can get an index past the last one.
            long index = Math.min(Duration.between(since, bucket.start()).dividedBy(width), count - 1L);
            long x = index * STEP + STEP / 2;
            if (bucket.averageMillis().isPresent()) {
                double y = PLOT_HEIGHT - (double) PLOT_HEIGHT * bucket.averageMillis().getAsInt() / top;
                // A tiny line after "M" makes a single point visible as a dot.
                line.append(index == previous + 1 ? "L" : "M").append(x).append(' ').append(Math.round(y));
                if (index != previous + 1) {
                    line.append("h0.01");
                }
                previous = index;
            }
            marks.append(column(bucket, index));
        }
        return """
                <div class="chart">
                <div class="y-axis" aria-hidden="true"><span>%d ms</span><span>%d ms</span><span>0</span></div>
                <svg class="response" viewBox="0 0 %d %d" preserveAspectRatio="none" role="img" \
                aria-label="Response time in the last 24 hours. The numbers are in the table below.">
                <path class="grid" d="M0 0.5H%3$dM0 %d.5H%3$dM0 %d.5H%3$d"/>
                <path class="line" d="%s"/>
                %s
                </svg>
                </div>
                <p class="chart-axis"><span>24 hours ago</span><span>12 hours ago</span><span>Now</span></p>\
                """.formatted(top, top / 2, count * STEP, HEIGHT, PLOT_HEIGHT / 2, PLOT_HEIGHT - 1, line, marks);
    }

    /** Rounds the largest value up to 1, 2, or 5 times a power of ten, at least 100. */
    static int axisTop(int max) {
        for (int scale = 100; ; scale *= 10) {
            for (int step : new int[] {1, 2, 5}) {
                if (max <= step * scale) {
                    return step * scale;
                }
            }
        }
    }

    /** An invisible column that shows the numbers on hover, and a red mark if a check failed. */
    private static String column(TimeBucket bucket, long index) {
        String text = Times.brief(bucket.start()).replaceAll("<[^>]+>", "") + " UTC: "
                + (bucket.averageMillis().isPresent() ? bucket.averageMillis().getAsInt() + " ms" : "no response")
                + (bucket.failed() > 0 ? ", " + bucket.failed() + " of " + bucket.total() + " checks failed" : "");
        String failed = bucket.failed() == 0 ? "" : "<rect class=\"failed\" x=\"" + (index * STEP + 1) + "\" y=\""
                + FAILED_TOP + "\" width=\"" + (STEP - 2) + "\" height=\"" + (HEIGHT - FAILED_TOP) + "\"/>";
        return "<g><title>" + text + "</title><rect class=\"hit\" x=\"" + index * STEP + "\" y=\"0\" width=\""
                + STEP + "\" height=\"" + HEIGHT + "\"/>" + failed + "</g>";
    }
}
