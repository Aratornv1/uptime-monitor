package com.uptimemonitor.alert;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TelegramSenderTest {

    private final AtomicReference<String> received = new AtomicReference<>();
    private volatile int status = 200;
    private volatile String answer = "{\"ok\":true}";
    private HttpServer server;
    private TelegramSender sender;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            try (exchange) {
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                received.set(exchange.getRequestURI().getPath() + " " + URLDecoder.decode(body, StandardCharsets.UTF_8));
                byte[] response = answer.getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(status, response.length);
                exchange.getResponseBody().write(response);
            }
        });
        server.start();
        URI api = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
        sender = new TelegramSender(api, "123:secret-token", "42");
    }

    @AfterEach
    void stop() {
        sender.close();
        server.stop(0);
    }

    @Test
    void sendsTheMessage() {
        assertDoesNotThrow(() -> sender.send("Сайт & shop is down"));

        assertEquals("/bot123:secret-token/sendMessage chat_id=42&text=Сайт & shop is down", received.get());
    }

    @Test
    void reportsThePauseThatTelegramAsksFor() {
        status = 429;
        answer = "{\"ok\":false,\"description\":\"Too Many Requests\",\"parameters\":{\"retry_after\":75}}";

        SendFailedException error = assertThrows(SendFailedException.class, () -> sender.send("x"));

        assertEquals("Telegram answered 429: Too Many Requests", error.getMessage());
        assertEquals(Duration.ofSeconds(75), error.retryAfter());
    }

    @Test
    void neverPutsTheTokenIntoAnError() {
        server.stop(0);

        SendFailedException error = assertThrows(SendFailedException.class, () -> sender.send("x"));

        assertFalse(error.getMessage().contains("secret-token"));
    }
}
