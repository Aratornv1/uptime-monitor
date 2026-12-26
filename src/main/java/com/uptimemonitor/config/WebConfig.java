package com.uptimemonitor.config;

/**
 * How the web server runs.
 *
 * @param behindProxy the address of the client comes from the {@code X-Forwarded-For} header
 */
public record WebConfig(String host, int port, boolean behindProxy) {
}
