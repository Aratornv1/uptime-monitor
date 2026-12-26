package com.uptimemonitor.web.admin;

import com.uptimemonitor.web.http.Handler;
import com.uptimemonitor.web.http.Request;
import com.uptimemonitor.web.http.Response;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Calls a handler like a browser: it keeps the cookie and fills in the hidden token. */
final class Browser {

    private static final Pattern CSRF_TOKEN = Pattern.compile("name=\"csrf_token\" value=\"([^\"]+)\"");

    private final Handler site;
    private String cookie = "";
    private String csrfToken = "";

    Browser(Handler site) {
        this.site = site;
    }

    Response get(String path) {
        return send("GET", path, "");
    }

    Response post(String path, Map<String, String> fields) {
        Map<String, String> all = new HashMap<>(fields);
        all.putIfAbsent("csrf_token", csrfToken);
        return send("POST", path, all.entrySet().stream()
                .map(field -> encode(field.getKey()) + "=" + encode(field.getValue()))
                .collect(Collectors.joining("&")));
    }

    static String text(Response response) {
        return new String(response.body(), StandardCharsets.UTF_8);
    }

    private Response send(String method, String path, String body) {
        Map<String, String> headers = new HashMap<>(Map.of("content-type", "application/x-www-form-urlencoded"));
        if (!cookie.isEmpty()) {
            headers.put("cookie", "other=1; " + cookie);
        }
        List<String> parts = List.of(path.substring(1).split("/", -1));
        Response response = site.handle(new Request(method, parts, headers, Map.of(),
                body.getBytes(StandardCharsets.UTF_8), "192.0.2.1"));

        String newCookie = response.headers().get("Set-Cookie");
        if (newCookie != null) {
            cookie = newCookie.substring(0, newCookie.indexOf(';'));
        }
        Matcher token = CSRF_TOKEN.matcher(text(response));
        if (token.find()) {
            csrfToken = token.group(1);
        }
        return response;
    }

    private static String encode(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }
}
