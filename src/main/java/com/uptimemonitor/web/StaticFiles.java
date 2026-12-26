package com.uptimemonitor.web;

import com.uptimemonitor.web.http.Handler;
import com.uptimemonitor.web.http.HttpException;
import com.uptimemonitor.web.http.Request;
import com.uptimemonitor.web.http.Response;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Serves the files of the {@code static} folder. Only the listed files exist for the browser, so a
 * request cannot reach any other file.
 */
final class StaticFiles implements Handler {

    private static final Map<String, String> CONTENT_TYPES = Map.of(
            "base.css", "text/css; charset=utf-8",
            "status.css", "text/css; charset=utf-8",
            "favicon.svg", "image/svg+xml",
            "bricolage-grotesque.woff2", "font/woff2");

    private final Map<String, Response> files = new HashMap<>();

    StaticFiles() {
        CONTENT_TYPES.forEach((name, type) -> files.put(name, load(name, type)));
    }

    @Override
    public Response handle(Request request) {
        Response file = files.get(request.pathParameter("file"));
        if (file == null) {
            throw HttpException.notFound();
        }
        return file;
    }

    private static Response load(String name, String contentType) {
        try (InputStream input = StaticFiles.class.getResourceAsStream("/static/" + name)) {
            if (input == null) {
                throw new IllegalStateException("Static file not found: " + name);
            }
            return new Response(200,
                    Map.of("Content-Type", contentType, "Cache-Control", "public, max-age=3600"),
                    input.readAllBytes());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
