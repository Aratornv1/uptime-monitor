package com.uptimemonitor.check;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import com.uptimemonitor.monitor.Monitor;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@Timeout(15)
class HttpCheckerTest {

    private static final Instant NOW = Instant.parse("2026-12-26T10:00:00Z");

    private final CountDownLatch release = new CountDownLatch(1);
    private final ExecutorService serverThreads = Executors.newVirtualThreadPerTaskExecutor();
    private final HttpChecker checker = new HttpChecker(Clock.fixed(NOW, ZoneOffset.UTC));
    private HttpServer server;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.setExecutor(serverThreads);
        server.start();
    }

    @AfterEach
    void stopServer() {
        release.countDown();
        checker.close();
        server.stop(0);
        serverThreads.shutdownNow();
    }

    @ParameterizedTest
    @CsvSource({"200, true", "301, true", "404, false", "500, false"})
    void recordsTheStatusCode(int statusCode, boolean success) throws Exception {
        respondWith("/", statusCode);

        CheckResult result = checker.check(monitor(serverUrl("/"), 5));

        assertEquals(success, result.success());
        assertEquals(OptionalInt.of(statusCode), result.statusCode());
        assertEquals(NOW, result.checkedAt());
        assertTrue(result.responseTime().isPresent());
    }

    @Test
    void doesNotFollowRedirects() throws Exception {
        server.createContext("/old", exchange -> {
            exchange.getResponseHeaders().add("Location", "/broken");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        respondWith("/broken", 500);

        CheckResult result = checker.check(monitor(serverUrl("/old"), 5));

        assertEquals(OptionalInt.of(302), result.statusCode());
    }

    @Test
    void reportsATimeoutWhenTheSiteDoesNotAnswer() throws Exception {
        server.createContext("/", exchange -> waitForRelease());

        assertError(CheckError.TIMEOUT, checker.check(monitor(serverUrl("/"), 1)));
    }

    @Test
    void doesNotWaitForASlowBody() throws Exception {
        server.createContext("/", exchange -> {
            exchange.sendResponseHeaders(200, 1_000);
            exchange.getResponseBody().write('a');
            exchange.getResponseBody().flush();
            waitForRelease();
        });

        long start = System.nanoTime();
        CheckResult result = checker.check(monitor(serverUrl("/"), 10));
        Duration elapsed = Duration.ofNanos(System.nanoTime() - start);

        assertTrue(result.success());
        assertTrue(elapsed.compareTo(Duration.ofSeconds(5)) < 0, "The check took " + elapsed);
    }

    @Test
    void reportsARefusedConnection() throws Exception {
        int closedPort;
        try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            closedPort = socket.getLocalPort();
        }

        assertError(CheckError.CONNECTION_REFUSED,
                checker.check(monitor("http://127.0.0.1:" + closedPort + "/", 5)));
    }

    @Test
    void reportsAnUnknownHost() throws Exception {
        assertError(CheckError.DNS_ERROR, checker.check(monitor("http://does-not-exist.invalid/", 10)));
    }

    @Test
    void reportsATlsErrorWhenTheServerDoesNotUseTls() throws Exception {
        respondWith("/", 200);

        assertError(CheckError.TLS_ERROR,
                checker.check(monitor(serverUrl("/").replace("http://", "https://"), 5)));
    }

    @Test
    void reportsAConnectionThatWasClosedEarly() throws Exception {
        server.createContext("/", exchange -> exchange.close());

        assertError(CheckError.CONNECTION_ERROR, checker.check(monitor(serverUrl("/"), 5)));
    }

    private static void assertError(CheckError expected, CheckResult result) {
        assertEquals(Optional.of(expected), result.error());
        assertTrue(result.statusCode().isEmpty());
    }

    private void respondWith(String path, int statusCode) {
        server.createContext(path, exchange -> {
            exchange.sendResponseHeaders(statusCode, -1);
            exchange.close();
        });
    }

    private void waitForRelease() {
        try {
            release.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private String serverUrl(String path) {
        return "http://127.0.0.1:" + server.getAddress().getPort() + path;
    }

    private static Monitor monitor(String url, int timeoutSeconds) {
        return new Monitor(1, "Test", URI.create(url), Monitor.DEFAULT_INTERVAL,
                Duration.ofSeconds(timeoutSeconds), Monitor.DEFAULT_FAILURE_THRESHOLD);
    }
}
