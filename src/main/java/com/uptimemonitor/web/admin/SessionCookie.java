package com.uptimemonitor.web.admin;

import com.uptimemonitor.auth.Session;
import com.uptimemonitor.auth.SessionStore;
import com.uptimemonitor.web.http.Request;
import java.util.Optional;
import java.util.stream.Stream;

/** Writes and reads the cookie that contains the session ID. */
final class SessionCookie {

    private final String name;
    private final String attributes;

    /** @param secure {@code false} only for local work without HTTPS */
    SessionCookie(boolean secure) {
        // Browsers accept the __Host- prefix only for secure cookies of exactly this host.
        name = secure ? "__Host-session" : "session";
        attributes = "; Path=/; HttpOnly; SameSite=Lax" + (secure ? "; Secure" : "");
    }

    String create(Session session) {
        return name + "=" + session.id() + attributes + "; Max-Age=" + SessionStore.LIFETIME.toSeconds();
    }

    String delete() {
        return name + "=" + attributes + "; Max-Age=0";
    }

    Optional<String> readId(Request request) {
        return request.header("cookie").stream()
                .flatMap(cookies -> Stream.of(cookies.split(";")))
                .map(cookie -> cookie.strip().split("=", 2))
                .filter(parts -> parts.length == 2 && parts[0].equals(name))
                .map(parts -> parts[1])
                .findFirst();
    }
}
