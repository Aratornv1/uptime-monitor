package com.uptimemonitor.web.http;

/** Adds headers that limit what a browser may do with our pages. */
public final class SecurityHeaders implements Handler {

    /** Pages use only our own styles, fonts, and images. Scripts are not allowed at all. */
    private static final String CONTENT_SECURITY_POLICY = String.join("; ",
            "default-src 'none'",
            "style-src 'self'",
            "font-src 'self'",
            "img-src 'self'",
            "form-action 'self'",
            "base-uri 'none'",
            "frame-ancestors 'none'");

    private final Handler next;

    public SecurityHeaders(Handler next) {
        this.next = next;
    }

    @Override
    public Response handle(Request request) {
        return next.handle(request)
                .withHeader("Content-Security-Policy", CONTENT_SECURITY_POLICY)
                .withHeader("X-Content-Type-Options", "nosniff")
                .withHeader("Referrer-Policy", "same-origin");
    }
}
