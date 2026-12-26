package com.uptimemonitor.alert;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Sends messages with the Telegram Bot API. */
public final class TelegramSender implements AlertSender {

    public static final URI TELEGRAM = URI.create("https://api.telegram.org");

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    // The answers are small and have a fixed format, so two patterns replace a JSON library.
    private static final Pattern RETRY_AFTER = Pattern.compile("\"retry_after\"\\s*:\\s*(\\d{1,9})");
    private static final Pattern DESCRIPTION = Pattern.compile("\"description\"\\s*:\\s*\"([^\"\\\\]{0,200})");

    private final ExecutorService threads = Executors.newVirtualThreadPerTaskExecutor();
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(TIMEOUT).executor(threads).build();
    private final URI sendMessage;
    private final String chatId;

    /** The token is part of the address, so the address must never reach the log. */
    public TelegramSender(URI api, String token, String chatId) {
        this.sendMessage = api.resolve("/bot" + token + "/sendMessage");
        this.chatId = chatId;
    }

    @Override
    public void send(String message) throws SendFailedException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(sendMessage)
                .timeout(TIMEOUT)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(BodyPublishers.ofString("chat_id=" + encode(chatId) + "&text=" + encode(message)))
                .build();
        HttpResponse<String> response;
        try {
            response = client.send(request, BodyHandlers.ofString());
        } catch (IOException e) {
            // Only the type of the error: its text could contain the address.
            throw new SendFailedException("Telegram is unavailable: " + e.getClass().getSimpleName());
        }
        if (response.statusCode() != 200) {
            throw new SendFailedException(
                    "Telegram answered " + response.statusCode() + ": "
                            + find(DESCRIPTION, response.body(), "no description"),
                    Duration.ofSeconds(Long.parseLong(find(RETRY_AFTER, response.body(), "0"))));
        }
    }

    @Override
    public void close() {
        client.shutdownNow();
        threads.shutdownNow();
    }

    private static String find(Pattern pattern, String text, String otherwise) {
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? matcher.group(1) : otherwise;
    }

    private static String encode(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }
}
