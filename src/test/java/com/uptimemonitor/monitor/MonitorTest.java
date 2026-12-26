package com.uptimemonitor.monitor;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.net.URI;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class MonitorTest {

    private static final URI URL = URI.create("https://example.com");

    @Test
    void usesTheDocumentedDefaults() {
        Monitor monitor = Monitor.withDefaults(1, "Example", URL);

        assertEquals(Duration.ofSeconds(60), monitor.interval());
        assertEquals(Duration.ofSeconds(10), monitor.timeout());
        assertEquals(2, monitor.failureThreshold());
    }

    @ParameterizedTest
    @CsvSource({"30, 1, 1", "86400, 20, 10"})
    void acceptsValuesAtTheLimits(int interval, int timeout, int threshold) {
        assertDoesNotThrow(() -> create("Example", URL, interval, timeout, threshold));
    }

    @ParameterizedTest
    @CsvSource({
        "29, 10, 2",
        "86401, 10, 2",
        "60, 0, 2",
        "60, 21, 2",
        "60, 10, 0",
        "60, 10, 11"
    })
    void rejectsValuesOutsideTheLimits(int interval, int timeout, int threshold) {
        assertThrows(IllegalArgumentException.class, () -> create("Example", URL, interval, timeout, threshold));
    }

    @Test
    void limitsTheNameLength() {
        assertDoesNotThrow(() -> Monitor.withDefaults(1, "a".repeat(100), URL));
        assertThrows(IllegalArgumentException.class, () -> Monitor.withDefaults(1, "a".repeat(101), URL));
        assertThrows(IllegalArgumentException.class, () -> Monitor.withDefaults(1, " ", URL));
    }

    @Test
    void limitsTheUrlLength() {
        String base = "https://example.com/";
        URI longest = URI.create(base + "a".repeat(2_048 - base.length()));

        assertDoesNotThrow(() -> Monitor.withDefaults(1, "Example", longest));
        assertThrows(IllegalArgumentException.class,
                () -> Monitor.withDefaults(1, "Example", URI.create(longest + "a")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ftp://example.com", "file:///etc/passwd", "example.com", "https:///path", "mailto:a@example.com"})
    void rejectsUrlsThatAreNotHttp(String url) {
        assertThrows(IllegalArgumentException.class, () -> Monitor.withDefaults(1, "Example", URI.create(url)));
    }

    private static Monitor create(String name, URI url, int interval, int timeout, int threshold) {
        return new Monitor(1, name, url, Duration.ofSeconds(interval), Duration.ofSeconds(timeout), threshold);
    }
}
