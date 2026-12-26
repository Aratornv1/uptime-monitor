package com.uptimemonitor.alert;

import com.uptimemonitor.db.Database;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/** Sends the alerts from the outbox. No database connection is held while a message is on its way. */
public final class Notifier implements AutoCloseable {

    private static final Duration PAUSE = Duration.ofSeconds(5);
    private static final Duration SHUTDOWN_TIMEOUT = Duration.ofSeconds(15);
    private static final int BATCH_SIZE = 10;

    private static final Logger LOG = System.getLogger(Notifier.class.getName());

    private final Database database;
    private final Outbox outbox;
    private final AlertSender sender;
    private final ScheduledExecutorService thread =
            Executors.newSingleThreadScheduledExecutor(Thread.ofPlatform().name("notifier").factory());

    public Notifier(Database database, Outbox outbox, AlertSender sender) {
        this.database = database;
        this.outbox = outbox;
        this.sender = sender;
    }

    public void start() {
        thread.scheduleWithFixedDelay(this::runSafely, 0, PAUSE.toMillis(), TimeUnit.MILLISECONDS);
    }

    /** Sends every alert that is due now. */
    void sendDue() throws InterruptedException {
        for (PendingAlert alert : database.withConnection(connection -> outbox.claim(connection, BATCH_SIZE))) {
            send(alert);
        }
    }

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

    private void send(PendingAlert alert) throws InterruptedException {
        try {
            sender.send(AlertMessage.of(alert));
        } catch (SendFailedException e) {
            Duration delay = RetryPolicy.delay(alert.attempts(), e.retryAfter());
            LOG.log(Level.WARNING, "Alert " + alert.id() + " was not sent; trying again in "
                    + delay.toSeconds() + " s. " + e.getMessage());
            database.withConnection(connection -> {
                outbox.markFailed(connection, alert.id(), delay, e.getMessage());
                return null;
            });
            return;
        }
        database.withConnection(connection -> {
            outbox.markSent(connection, alert.id());
            return null;
        });
    }

    private void runSafely() {
        try {
            sendDue();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (RuntimeException e) {
            // An exception that leaves this method would cancel all future runs without a message.
            LOG.log(Level.ERROR, "Could not send alerts; trying again in " + PAUSE.toSeconds() + " s", e);
        }
    }
}
