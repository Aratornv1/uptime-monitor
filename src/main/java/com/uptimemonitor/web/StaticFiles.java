package com.uptimemonitor.web;

import com.uptimemonitor.web.http.Handler;
import com.uptimemonitor.web.http.HttpException;
import com.uptimemonitor.web.http.Request;
import com.uptimemonitor.web.http.Response;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;

/**
 * Serves the files of the {@code static} folder. Only the listed files exist for the browser, so a
 * request cannot reach any other file. The browser keeps a copy, but asks every time whether it is
 * still current, so a new version of the service never appears with old styles.
 */
final class StaticFiles implements Handler {

    private static final Map<String, String> CONTENT_TYPES = Map.of(
            "base.css", "text/css; charset=utf-8",
            "status.css", "text/css; charset=utf-8",
            "admin.css", "text/css; charset=utf-8",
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
        boolean unchanged = request.header("if-none-match").equals(Optional.of(file.headers().get("ETag")));
        return unchanged ? new Response(304, file.headers(), new byte[0]) : file;
    }

    private static Response load(String name, String contentType) {
        try (InputStream input = StaticFiles.class.getResourceAsStream("/static/" + name)) {
            if (input == null) {
                throw new IllegalStateException("Static file not found: " + name);
            }
            byte[] content = input.readAllBytes();
            return new Response(200,
                    Map.of("Content-Type", contentType, "Cache-Control", "no-cache", "ETag", entityTag(content)),
                    content);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** The tag changes together with the content. */
    private static String entityTag(byte[] content) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(content);
            return '"' + HexFormat.of().formatHex(hash, 0, 8) + '"';
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Every Java platform supports SHA-256", e);
        }
    }
}
