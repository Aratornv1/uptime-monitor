package com.uptimemonitor.config;

/** Where alerts are sent. */
public record TelegramConfig(String token, String chatId) {

    /** Hides the values, so the token cannot reach the log by accident. */
    @Override
    public String toString() {
        return "TelegramConfig[hidden]";
    }
}
