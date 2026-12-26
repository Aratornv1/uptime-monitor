package com.uptimemonitor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.uptimemonitor.check.CheckError;
import com.uptimemonitor.check.CheckResult;
import com.uptimemonitor.monitor.Monitor;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class AppTest {

    private static final Instant NOW = Instant.parse("2026-12-26T10:00:00Z");
    private static final Monitor MONITOR = Monitor.withDefaults(1, "example.com", URI.create("https://example.com"));

    @Test
    void createsOneMonitorForEachUrl() {
        List<Monitor> monitors = App.parseMonitors(new String[] {"https://example.com", "https://example.org/status"});

        assertEquals(List.of("example.com", "example.org"), monitors.stream().map(Monitor::name).toList());
    }

    @Test
    void explainsWhichUrlIsInvalid() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> App.parseMonitors(new String[] {"https://example.com", "ftp://example.org"}));

        assertTrue(error.getMessage().contains("ftp://example.org"));
    }

    @Test
    void showsTheUsageWithoutArguments() {
        IllegalArgumentException error =
                assertThrows(IllegalArgumentException.class, () -> App.parseMonitors(new String[0]));

        assertTrue(error.getMessage().startsWith("Usage:"));
    }

    @Test
    void formatsResults() {
        assertEquals("2026-12-26T10:00:00Z OK   example.com 200 in 120 ms",
                App.format(MONITOR, CheckResult.answered(NOW, 200, Duration.ofMillis(120))));
        assertEquals("2026-12-26T10:00:00Z FAIL example.com 503 in 80 ms",
                App.format(MONITOR, CheckResult.answered(NOW, 503, Duration.ofMillis(80))));
        assertEquals("2026-12-26T10:00:00Z FAIL example.com TIMEOUT",
                App.format(MONITOR, CheckResult.failed(NOW, CheckError.TIMEOUT)));
    }
}
