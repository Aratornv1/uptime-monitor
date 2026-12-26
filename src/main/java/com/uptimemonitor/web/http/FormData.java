package com.uptimemonitor.web.http;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** The fields of a submitted HTML form. */
public record FormData(Map<String, String> fields) {

    public static final String CONTENT_TYPE = "application/x-www-form-urlencoded";

    public FormData {
        fields = Map.copyOf(fields);
    }

    /** Reads the body of a form. If a field is repeated, the first value counts. */
    static FormData parse(byte[] body) {
        Map<String, String> fields = new HashMap<>();
        for (String pair : new String(body, StandardCharsets.UTF_8).split("&")) {
            String[] parts = pair.split("=", 2);
            if (!parts[0].isEmpty()) {
                fields.putIfAbsent(decode(parts[0]), parts.length == 2 ? decode(parts[1]) : "");
            }
        }
        return new FormData(fields);
    }

    /** Returns the value, or an empty string if the field is missing. */
    public String get(String name) {
        return fields.getOrDefault(name, "");
    }

    private static String decode(String text) {
        try {
            return URLDecoder.decode(text, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            throw HttpException.badRequest();
        }
    }
}
