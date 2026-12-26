package com.uptimemonitor.alert;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;

/** Writes alerts to the log. It is used when Telegram is not configured. */
public final class LogSender implements AlertSender {

    private static final Logger LOG = System.getLogger(LogSender.class.getName());

    @Override
    public void send(String message) {
        LOG.log(Level.INFO, "Alert: " + message.replace('\n', ' '));
    }
}
