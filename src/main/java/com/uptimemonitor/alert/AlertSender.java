package com.uptimemonitor.alert;

/** Delivers one message to the admin. */
@FunctionalInterface
public interface AlertSender {

    /** @throws SendFailedException if the message must be sent again later */
    void send(String message) throws SendFailedException, InterruptedException;
}
