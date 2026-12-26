package com.uptimemonitor.alert;

import com.uptimemonitor.db.Database;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.time.Duration;

/** Sends the alerts from the outbox. No database connection is held while a message is on its way. */
public final class Notifier {

    private static final int BATCH_SIZE = 10;

    private static final Logger LOG = System.getLogger(Notifier.class.getName());

    private final Database database;
    private final Outbox outbox;
    private final AlertSender sender;

    public Notifier(Database database, Outbox outbox, AlertSender sender) {
        this.database = database;
        this.outbox = outbox;
        this.sender = sender;
    }

    /** Sends every alert that is due now. */
    public void sendDue() throws InterruptedException {
        for (PendingAlert alert : database.withConnection(connection -> outbox.claim(connection, BATCH_SIZE))) {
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
}
