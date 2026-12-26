package com.uptimemonitor.web.http;

import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Reads a request from the HTTP server of the JDK. */
final class RequestReader {

    static final int MAX_BODY_BYTES = 16 * 1024;

    private RequestReader() {
    }

    /** @throws HttpException if the path is damaged or the body is too large */
    static Request read(HttpExchange exchange) throws IOException {
        return new Request(
                exchange.getRequestMethod(),
                Paths.split(exchange.getRequestURI().getRawPath()),
                readHeaders(exchange),
                Map.of(),
                readBody(exchange),
                exchange.getRemoteAddress().getAddress().getHostAddress());
    }

    private static Map<String, String> readHeaders(HttpExchange exchange) {
        Map<String, String> headers = new HashMap<>();
        exchange.getRequestHeaders().forEach(
                (name, values) -> headers.put(name.toLowerCase(Locale.ROOT), String.join(", ", values)));
        return headers;
    }

    private static byte[] readBody(HttpExchange exchange) throws IOException {
        // One extra byte shows that the body is too large without reading all of it.
        byte[] body = exchange.getRequestBody().readNBytes(MAX_BODY_BYTES + 1);
        if (body.length > MAX_BODY_BYTES) {
            throw HttpException.contentTooLarge();
        }
        return body;
    }
}
