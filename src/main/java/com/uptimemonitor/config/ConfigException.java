package com.uptimemonitor.config;

/** The configuration is missing or invalid. The message is safe to show to the user. */
public final class ConfigException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ConfigException(String message) {
        super(message);
    }
}
