package com.uptimemonitor.alert;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.time.Duration;

/** Sends the alerts from the outbox. No database connection is held while a message is on its way. */
public final class Notifier {

    private static final int BATCH_SIZE = 10;

    private static final Logger LOG = System.getLogger(Notifier.class.getName());

    private final AlertQueue queue;
    private final AlertSender sender;

    public Notifier(AlertQueue queue, AlertSender sender) {
        this.queue = queue;
        this.sender = sender;
    }

    /** Sends every alert that is due now. */
    public void sendDue() throws InterruptedException {
        for (PendingAlert alert : queue.claim(BATCH_SIZE)) {
            send(alert);
        }
    }

    private void send(PendingAlert alert) throws InterruptedException {
        try {
            sender.send(AlertMessage.of(alert));
        } catch (SendFailedException e) {
            Duration delay = RetryPolicy.delay(alert.attempts(), e.retryAfter());
            LOG.log(Level.WARNING, "Alert " + alert.id() + " was not sent; trying again in "
                    + delay.toSeconds() + " s. " + e.getMessage());
            queue.markFailed(alert.id(), delay, e.getMessage());
            return;
        }
        queue.markSent(alert.id());
    }
}
