package com.uptimemonitor.check;

/** The reason why a check failed. */
public enum CheckError {
    /** The response headers did not arrive in time. */
    TIMEOUT,
    /** The host name could not be resolved. */
    DNS_ERROR,
    /** The host did not accept the connection. */
    CONNECTION_REFUSED,
    /** The secure connection could not be established. */
    TLS_ERROR,
    /** The site answered with a status code outside 200 to 399. */
    HTTP_STATUS,
    /** The host is in a private or reserved network, so no request was sent. */
    BLOCKED_ADDRESS,
    /** Any other network problem, such as a connection that was closed early. */
    CONNECTION_ERROR;

    /** A name for people, used in alerts and on the pages. */
    public String description() {
        return switch (this) {
            case TIMEOUT -> "timeout";
            case DNS_ERROR -> "DNS error";
            case CONNECTION_REFUSED -> "connection refused";
            case TLS_ERROR -> "TLS error";
            case HTTP_STATUS -> "HTTP error status";
            case BLOCKED_ADDRESS -> "blocked address";
            case CONNECTION_ERROR -> "connection error";
        };
    }
}
