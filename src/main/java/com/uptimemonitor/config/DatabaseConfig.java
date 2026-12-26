package com.uptimemonitor.config;

/** How to connect to the database. */
public record DatabaseConfig(String url, String user, String password) {

    /** Hides the values, so a secret cannot reach the log by accident. */
    @Override
    public String toString() {
        return "DatabaseConfig[hidden]";
    }
}
