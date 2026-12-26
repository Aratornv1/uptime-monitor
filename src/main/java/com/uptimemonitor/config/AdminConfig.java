package com.uptimemonitor.config;

import com.uptimemonitor.auth.PasswordHash;

/**
 * How the admin logs in.
 *
 * @param secureCookie sends the session cookie only over HTTPS
 */
public record AdminConfig(PasswordHash passwordHash, boolean secureCookie) {
}
