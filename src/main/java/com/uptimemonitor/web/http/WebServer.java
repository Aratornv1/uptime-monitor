package com.uptimemonitor.web.http;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Connects the HTTP server of the JDK to a {@link Handler}. */
public final class WebServer implements AutoCloseable {

    private static final int STOP_DELAY_SECONDS = 1;

    static {
        // Without these limits, a client could keep a connection busy forever by sending data slowly.
        System.setProperty("sun.net.httpserver.maxReqTime", "30");
        System.setProperty("sun.net.httpserver.maxRspTime", "30");
    }

    private final HttpServer server;
    private final ExecutorService threads = Executors.newVirtualThreadPerTaskExecutor();

    private WebServer(HttpServer server) {
        this.server = server;
    }

    /** Starts the server. Port 0 chooses a free port. */
    public static WebServer start(String host, int port, Handler handler) {
        try {
            WebServer webServer = new WebServer(HttpServer.create(new InetSocketAddress(host, port), 0));
            webServer.server.setExecutor(webServer.threads);
            webServer.server.createContext("/", exchange -> answer(exchange, handler));
            webServer.server.start();
            return webServer;
        } catch (IOException e) {
            throw new UncheckedIOException("Could not start the web server on " + host + ":" + port
                    + ": " + e.getMessage(), e);
        }
    }

    public int port() {
        return server.getAddress().getPort();
    }

    @Override
    public void close() {
        server.stop(STOP_DELAY_SECONDS);
        threads.close();
    }

    private static void answer(HttpExchange exchange, Handler handler) throws IOException {
        try (exchange) {
            Response response = respond(exchange, handler);
            response.headers().forEach(exchange.getResponseHeaders()::set);
            boolean hasBody = response.body().length > 0 && !exchange.getRequestMethod().equals("HEAD");
            exchange.sendResponseHeaders(response.status(), hasBody ? response.body().length : -1);
            if (hasBody) {
                exchange.getResponseBody().write(response.body());
            }
        }
    }

    private static Map<String, String> readHeaders(HttpExchange exchange) {
        Map<String, String> headers = new HashMap<>();
        exchange.getRequestHeaders().forEach(
                (name, values) -> headers.put(name.toLowerCase(Locale.ROOT), String.join(", ", values)));
        return headers;
    }

    private static Response respond(HttpExchange exchange, Handler handler) {
        try {
            return handler.handle(new Request(
                    exchange.getRequestMethod(),
                    Paths.split(exchange.getRequestURI().getRawPath()),
                    readHeaders(exchange),
                    Map.of()));
        } catch (HttpException e) {
            // The path could not be read, so the request never reached the handler.
            return Response.text(e.status(), "Bad request");
        }
    }
}
