package com.uptimemonitor.alert;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.uptimemonitor.check.CheckError;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** The notifier with a queue in memory, so no database is needed. */
class NotifierRetryTest {

    private final List<String> events = new ArrayList<>();

    private final AlertQueue queue = new AlertQueue() {
        @Override
        public List<PendingAlert> claim(int limit) {
            return List.of(alert(1, "Broken"), alert(2, "Fine"));
        }

        @Override
        public void markSent(long id) {
            events.add("sent " + id);
        }

        @Override
        public void markFailed(long id, Duration delay, String error) {
            events.add("failed " + id + ", again in " + delay.toSeconds() + " s: " + error);
        }
    };

    @Test
    void aFailedAlertDoesNotStopTheNextOne() throws InterruptedException {
        AlertSender sender = message -> {
            if (message.startsWith("Broken")) {
                throw new SendFailedException("no connection");
            }
        };

        new Notifier(queue, sender).sendDue();

        assertEquals(List.of("failed 1, again in 30 s: no connection", "sent 2"), events);
    }

    private static PendingAlert alert(long id, String name) {
        return new PendingAlert(id, AlertKind.DOWN, name, CheckError.TIMEOUT,
                Instant.parse("2026-12-26T10:00:00Z"), Optional.empty(), 0);
    }
}
