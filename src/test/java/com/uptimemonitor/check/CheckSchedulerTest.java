package com.uptimemonitor.check;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.uptimemonitor.monitor.Monitor;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

@Timeout(10)
class CheckSchedulerTest {

    private static final Duration TICK = Duration.ofMillis(10);
    private static final CheckResult OK =
            CheckResult.answered(Instant.parse("2026-12-26T10:00:00Z"), 200, Duration.ofMillis(5));

    @Test
    void aSlowSiteDoesNotDelayOthers() throws Exception {
        CountDownLatch slowSite = new CountDownLatch(1);
        CountDownLatch fastResults = new CountDownLatch(2);
        Checker checker = monitor -> {
            if (monitor.id() == 1) {
                slowSite.await();
            }
            return OK;
        };

        try (CheckScheduler scheduler = scheduler(inMemory(3), checker, (monitor, _) -> {
            if (monitor.id() != 1) {
                fastResults.countDown();
            }
        }, 50)) {
            scheduler.start();
            assertTrue(fastResults.await(5, TimeUnit.SECONDS));
            slowSite.countDown();
        }
    }

    @Test
    void neverRunsMoreChecksThanAllowed() throws Exception {
        AtomicInteger running = new AtomicInteger();
        AtomicInteger highest = new AtomicInteger();
        CountDownLatch results = new CountDownLatch(20);
        Checker checker = _ -> {
            highest.accumulateAndGet(running.incrementAndGet(), Math::max);
            Thread.sleep(20);
            running.decrementAndGet();
            return OK;
        };

        try (CheckScheduler scheduler = scheduler(inMemory(20), checker, (_, _) -> results.countDown(), 3)) {
            scheduler.start();
            assertTrue(results.await(5, TimeUnit.SECONDS));
        }
        assertEquals(3, highest.get());
    }

    @Test
    void continuesAfterAnExceptionWhileClaiming() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        CountDownLatch result = new CountDownLatch(1);
        DueMonitors failsOnce = _ -> switch (calls.incrementAndGet()) {
            case 1 -> throw new IllegalStateException("Expected by the test");
            case 2 -> monitors(1);
            default -> List.of();
        };

        try (CheckScheduler scheduler = scheduler(failsOnce, _ -> OK, (_, _) -> result.countDown(), 50)) {
            scheduler.start();
            assertTrue(result.await(5, TimeUnit.SECONDS));
        }
    }

    @Test
    void releasesThePermitWhenACheckFailsUnexpectedly() throws Exception {
        CountDownLatch result = new CountDownLatch(1);
        Checker checker = monitor -> {
            if (monitor.id() == 1) {
                throw new IllegalStateException("Expected by the test");
            }
            return OK;
        };

        try (CheckScheduler scheduler = scheduler(inMemory(2), checker, (_, _) -> result.countDown(), 1)) {
            scheduler.start();
            assertTrue(result.await(5, TimeUnit.SECONDS));
        }
    }

    @Test
    void closeWaitsForRunningChecks() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        Queue<CheckResult> results = new ConcurrentLinkedQueue<>();
        Checker checker = _ -> {
            started.countDown();
            Thread.sleep(200);
            return OK;
        };

        CheckScheduler scheduler = scheduler(inMemory(1), checker, (_, result) -> results.add(result), 50);
        scheduler.start();
        assertTrue(started.await(5, TimeUnit.SECONDS));
        scheduler.close();

        assertEquals(List.of(OK), List.copyOf(results));
    }

    private static CheckScheduler scheduler(DueMonitors due, Checker checker, ResultListener listener, int limit) {
        return new CheckScheduler(due, checker, listener, limit, TICK);
    }

    private static DueMonitors inMemory(int count) {
        return new InMemoryDueMonitors(monitors(count), Clock.systemUTC());
    }

    private static List<Monitor> monitors(int count) {
        return LongStream.rangeClosed(1, count)
                .mapToObj(id -> Monitor.withDefaults(id, "Test " + id, URI.create("https://example.com")))
                .toList();
    }
}
