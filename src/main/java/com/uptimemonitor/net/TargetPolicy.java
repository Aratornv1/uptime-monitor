package com.uptimemonitor.net;

/** Decides whether the service may send requests to a host. */
@FunctionalInterface
public interface TargetPolicy {

    enum Verdict {
        ALLOWED,
        /** The name has no address at the moment. */
        UNKNOWN_HOST,
        /** The host is in a private or reserved network. */
        BLOCKED
    }

    /** For local development and the console mode, where the person runs the service for themselves. */
    TargetPolicy ALLOW_ALL = _ -> Verdict.ALLOWED;

    /** @param host a name or an IP address, as returned by {@link java.net.URI#getHost()} */
    Verdict check(String host);
}
