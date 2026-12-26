package com.uptimemonitor.check;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.uptimemonitor.monitor.Monitor;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class FailureLogTest {

    private static final Instant NOW = Instant.parse("2026-12-26T10:00:00Z");

    private final Monitor monitor =
            Monitor.withDefaults(7, "Example", URI.create("https://user:secret@example.com:8443/health?token=abc"));

    @Test
    void describesTheRequestWithoutSecrets() {
        String line = FailureLog.line(monitor, CheckResult.answered(NOW, 503, Duration.ofMillis(132)));

        assertEquals("Check failed: monitor 7 GET https://example.com:8443/health -> "
                + "HTTP 503 Service Unavailable after 132 ms", line);
    }

    @Test
    void namesTheErrorWhenThereIsNoAnswer() {
        assertEquals("Check failed: monitor 7 GET https://example.com:8443/health -> timeout",
                FailureLog.line(monitor, CheckResult.failed(NOW, CheckError.TIMEOUT)));
    }

    @Test
    void passesEveryResultOn() {
        List<CheckResult> received = new ArrayList<>();
        FailureLog log = new FailureLog((_, result) -> received.add(result));
        CheckResult success = CheckResult.answered(NOW, 200, Duration.ofMillis(10));

        log.onResult(monitor, success);

        assertEquals(List.of(success), received);
    }
}
