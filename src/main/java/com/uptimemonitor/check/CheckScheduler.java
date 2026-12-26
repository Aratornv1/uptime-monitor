package com.uptimemonitor.check;

import com.uptimemonitor.monitor.Monitor;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/** Finds due monitors every second and runs each check in its own virtual thread. */
public final class CheckScheduler implements AutoCloseable {

    public static final int DEFAULT_MAX_CONCURRENT_CHECKS = 50;
    public static final Duration DEFAULT_TICK = Duration.ofSeconds(1);

    /** The longest check takes 20 seconds, so this leaves time to save its result. */
    private static final Duration SHUTDOWN_TIMEOUT = Duration.ofSeconds(25);

    private static final Logger LOG = System.getLogger(CheckScheduler.class.getName());

    private final DueMonitors dueMonitors;
    private final Checker checker;
    private final ResultListener listener;
    private final Duration tick;
    private final Semaphore permits;
    private final ScheduledExecutorService ticker =
            Executors.newSingleThreadScheduledExecutor(Thread.ofPlatform().name("check-scheduler").factory());
    private final ExecutorService workers =
            Executors.newThreadPerTaskExecutor(Thread.ofVirtual().name("check-", 0).factory());

    public CheckScheduler(DueMonitors dueMonitors, Checker checker, ResultListener listener) {
        this(dueMonitors, checker, listener, DEFAULT_MAX_CONCURRENT_CHECKS, DEFAULT_TICK);
    }

    CheckScheduler(DueMonitors dueMonitors, Checker checker, ResultListener listener,
            int maxConcurrentChecks, Duration tick) {
        this.dueMonitors = dueMonitors;
        this.checker = checker;
        this.listener = listener;
        this.tick = tick;
        this.permits = new Semaphore(maxConcurrentChecks);
    }

    public void start() {
        ticker.scheduleWithFixedDelay(this::startDueChecks, 0, tick.toMillis(), TimeUnit.MILLISECONDS);
    }

    /** Stops claiming monitors and waits for running checks to finish. */
    @Override
    public void close() {
        // The ticker must stop first. Otherwise, it could submit a check to a closed executor.
        stop(ticker);
        stop(workers);
    }

    private void startDueChecks() {
        try {
            // Only this thread takes permits, so there are always enough for the claimed monitors.
            int free = permits.availablePermits();
            if (free == 0) {
                return;
            }
            for (Monitor monitor : dueMonitors.claim(free)) {
                permits.acquireUninterruptibly();
                workers.execute(() -> runCheck(monitor));
            }
        } catch (RuntimeException e) {
            // An exception that leaves this method would cancel all future runs without a message.
            LOG.log(Level.ERROR, "Could not start checks; trying again in " + tick.toMillis() + " ms", e);
        }
    }

    private void runCheck(Monitor monitor) {
        try {
            listener.onResult(monitor, checker.check(monitor));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (RuntimeException e) {
            LOG.log(Level.ERROR, "Check of monitor " + monitor.id() + " failed unexpectedly", e);
        } finally {
            permits.release();
        }
    }

    private static void stop(ExecutorService executor) {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(SHUTDOWN_TIMEOUT.toSeconds(), TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
