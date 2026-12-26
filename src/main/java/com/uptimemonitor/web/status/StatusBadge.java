package com.uptimemonitor.web.status;

import com.uptimemonitor.monitor.MonitorStatus;

/** Shows a status with a word, a shape, and a color, so the color is never the only sign. */
final class StatusBadge {

    private StatusBadge() {
    }

    static String render(MonitorStatus status, boolean paused) {
        if (paused) {
            return badge("paused", "Paused", "<path d=\"M4 3h3v10H4zm5 0h3v10H9z\"/>");
        }
        return switch (status) {
            case UP -> badge("up", "Working", "<path d=\"M6.5 13 2 8.5 3.8 6.7l2.7 2.7L12.2 3.5 14 5.3z\"/>");
            case DOWN -> badge("down", "Down",
                    "<path d=\"m8 6.2 4-4L13.8 4l-4 4 4 4L12 13.8l-4-4-4 4L2.2 12l4-4-4-4L4 2.2z\"/>");
            case PENDING -> badge("pending", "Waiting", "<path d=\"M2 7h3v3H2zm4.5 0h3v3h-3zM11 7h3v3h-3z\"/>");
        };
    }

    private static String badge(String type, String text, String icon) {
        return "<span class=\"badge badge-" + type + "\"><svg viewBox=\"0 0 16 16\" aria-hidden=\"true\">"
                + icon + "</svg>" + text + "</span>";
    }
}
