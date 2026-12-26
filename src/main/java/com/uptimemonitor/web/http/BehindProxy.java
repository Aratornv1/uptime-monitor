package com.uptimemonitor.web.http;

/**
 * Takes the address of the client from the reverse proxy. Without it, all visitors would look like the
 * proxy, and a few wrong passwords from anyone would block the admin. Use it only when the service is
 * reachable through the proxy alone, because a client can send this header itself.
 */
public final class BehindProxy implements Handler {

    private final Handler next;

    public BehindProxy(Handler next) {
        this.next = next;
    }

    @Override
    public Response handle(Request request) {
        // The proxy adds its own value at the end, so only the last one can be trusted.
        String client = request.header("x-forwarded-for")
                .map(value -> value.substring(value.lastIndexOf(',') + 1).strip())
                .filter(value -> !value.isEmpty())
                .orElse(request.clientAddress());
        return next.handle(request.withClientAddress(client));
    }
}
