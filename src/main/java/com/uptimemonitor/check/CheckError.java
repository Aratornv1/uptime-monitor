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
    CONNECTION_ERROR
}
