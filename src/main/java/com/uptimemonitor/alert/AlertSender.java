package com.uptimemonitor.alert;

/** Delivers one message to the admin. */
@FunctionalInterface
public interface AlertSender extends AutoCloseable {

    /** @throws SendFailedException if the message must be sent again later */
    void send(String message) throws SendFailedException, InterruptedException;

    /** A sender that holds connections releases them here. */
    @Override
    default void close() {
    }
}
