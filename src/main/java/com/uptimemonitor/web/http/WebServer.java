package com.uptimemonitor.web.http;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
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

    private static Response respond(HttpExchange exchange, Handler handler) throws IOException {
        Request request;
        try {
            request = RequestReader.read(exchange);
        } catch (HttpException e) {
            // The request could not be read, so it never reaches the handler and its error pages.
            return Response.text(e.status(), e.status() == 413 ? "The request is too large" : "Bad request");
        }
        return handler.handle(request);
    }
}
