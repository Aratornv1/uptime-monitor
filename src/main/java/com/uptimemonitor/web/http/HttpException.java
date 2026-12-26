package com.uptimemonitor.web.http;

import java.util.Set;
import java.util.TreeSet;

/** Stops a request with an error status. */
public final class HttpException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int status;
    private final String allow;

    private HttpException(int status, String allow) {
        super("HTTP " + status);
        this.status = status;
        this.allow = allow;
    }

    public static HttpException badRequest() {
        return new HttpException(400, "");
    }

    public static HttpException notFound() {
        return new HttpException(404, "");
    }

    public static HttpException forbidden() {
        return new HttpException(403, "");
    }

    static HttpException contentTooLarge() {
        return new HttpException(413, "");
    }

    static HttpException methodNotAllowed(Set<String> allowedMethods) {
        return new HttpException(405, String.join(", ", new TreeSet<>(allowedMethods)));
    }

    public int status() {
        return status;
    }

    /** The value of the Allow header, or an empty string. */
    String allow() {
        return allow;
    }
}
