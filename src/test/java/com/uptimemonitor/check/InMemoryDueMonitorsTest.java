package com.uptimemonitor.check;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.uptimemonitor.monitor.Monitor;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

class InMemoryDueMonitorsTest {

    private final MovableClock clock = new MovableClock();

    @Test
    void returnsEveryMonitorOnceAndThenAfterItsInterval() {
        InMemoryDueMonitors due = new InMemoryDueMonitors(List.of(monitor(1, 30), monitor(2, 60)), clock);

        assertEquals(List.of(1L, 2L), claimIds(due, 10).stream().sorted().toList());
        assertEquals(List.of(), claimIds(due, 10));

        clock.advance(Duration.ofSeconds(30));
        assertEquals(List.of(1L), claimIds(due, 10));

        clock.advance(Duration.ofSeconds(30));
        assertEquals(List.of(1L, 2L), claimIds(due, 10).stream().sorted().toList());
    }

    @Test
    void leavesMonitorsOverTheLimitForTheNextClaim() {
        InMemoryDueMonitors due = new InMemoryDueMonitors(List.of(monitor(1, 60), monitor(2, 60), monitor(3, 60)), clock);

        assertEquals(2, claimIds(due, 2).size());
        assertEquals(1, claimIds(due, 2).size());
        assertEquals(0, claimIds(due, 2).size());
    }

    private static List<Long> claimIds(DueMonitors due, int limit) {
        return due.claim(limit).stream().map(Monitor::id).toList();
    }

    private static Monitor monitor(long id, int intervalSeconds) {
        return new Monitor(id, "Test", URI.create("https://example.com"), Duration.ofSeconds(intervalSeconds),
                Monitor.DEFAULT_TIMEOUT, Monitor.DEFAULT_FAILURE_THRESHOLD);
    }

    private static final class MovableClock extends Clock {
        private Instant now = Instant.parse("2026-12-26T10:00:00Z");

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }
}
