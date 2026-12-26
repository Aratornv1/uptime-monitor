package com.uptimemonitor.runtime;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/** Repeats a job in its own thread. A failed run is logged and does not stop the next ones. */
public final class PeriodicTask implements AutoCloseable {

    /** The work of one run. */
    @FunctionalInterface
    public interface Job {
        void run() throws InterruptedException;
    }

    private static final Duration SHUTDOWN_TIMEOUT = Duration.ofSeconds(15);

    private static final Logger LOG = System.getLogger(PeriodicTask.class.getName());

    private final String name;
    private final Job job;
    private final ScheduledExecutorService thread;

    private PeriodicTask(String name, Job job) {
        this.name = name;
        this.job = job;
        this.thread = Executors.newSingleThreadScheduledExecutor(Thread.ofPlatform().name(name).factory());
    }

    /** @param pause the time between the end of one run and the start of the next */
    public static PeriodicTask start(String name, Duration initialDelay, Duration pause, Job job) {
        PeriodicTask task = new PeriodicTask(name, job);
        task.thread.scheduleWithFixedDelay(
                task::runSafely, initialDelay.toMillis(), pause.toMillis(), TimeUnit.MILLISECONDS);
        return task;
    }

    /** Lets a running job finish, but does not start a new one. */
    @Override
    public void close() {
        thread.shutdown();
        try {
            if (!thread.awaitTermination(SHUTDOWN_TIMEOUT.toSeconds(), TimeUnit.SECONDS)) {
                thread.shutdownNow();
            }
        } catch (InterruptedException e) {
            thread.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    private void runSafely() {
        try {
            job.run();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (RuntimeException e) {
            // An exception that leaves this method would cancel all future runs without a message.
            LOG.log(Level.ERROR, "Task " + name + " failed; it will run again", e);
        }
    }
}
