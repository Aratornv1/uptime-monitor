package com.uptimemonitor.runtime;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class PeriodicTaskTest {

    @Test
    void continuesAfterAFailedRun() throws InterruptedException {
        CountDownLatch runs = new CountDownLatch(3);

        try (PeriodicTask _ = PeriodicTask.start("test", Duration.ZERO, Duration.ofMillis(10), () -> {
            runs.countDown();
            throw new IllegalStateException("Expected by the test");
        })) {
            assertTrue(runs.await(5, TimeUnit.SECONDS));
        }
    }
}
