package com.uptimemonitor.web.http;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Stream;

/** Splits paths of requests and routes. */
final class Paths {

    private Paths() {
    }

    /** Splits a raw path and decodes each part, so an encoded slash stays inside its part. */
    static List<String> split(String rawPath) {
        if (!rawPath.startsWith("/")) {
            throw HttpException.badRequest();
        }
        try {
            return Stream.of(rawPath.substring(1).split("/", -1)).map(Paths::decode).toList();
        } catch (IllegalArgumentException e) {
            throw HttpException.badRequest();
        }
    }

    private static String decode(String part) {
        // URLDecoder is made for forms, where a plus means a space. In a path, it is a normal character.
        return URLDecoder.decode(part.replace("+", "%2B"), StandardCharsets.UTF_8);
    }
}
