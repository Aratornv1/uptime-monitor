package com.uptimemonitor.config;

import com.uptimemonitor.auth.PasswordHash;
import java.util.Map;

/** The settings of the service, read from environment variables. */
public record Config(DatabaseConfig database, WebConfig web, AdminConfig admin, CheckConfig checks) {

    private static final String JDBC_PREFIX = "jdbc:postgresql:";

    /**
     * Reads the settings and reports every problem at once.
     *
     * @throws ConfigException if a variable is missing or invalid
     */
    public static Config from(Map<String, String> variables) {
        Environment environment = new Environment(variables);
        Config config = new Config(readDatabase(environment), readWeb(environment), readAdmin(environment),
                new CheckConfig(environment.optionalBoolean("ALLOW_PRIVATE_TARGETS", false)));
        environment.check();
        return config;
    }

    private static DatabaseConfig readDatabase(Environment environment) {
        String url = environment.required("DATABASE_URL");
        // The value is not repeated in the message because a JDBC URL can contain a password.
        if (!url.isEmpty() && !url.startsWith(JDBC_PREFIX)) {
            environment.addProblem("DATABASE_URL must start with " + JDBC_PREFIX);
        }
        return new DatabaseConfig(
                url, environment.required("DATABASE_USER"), environment.required("DATABASE_PASSWORD"));
    }

    private static WebConfig readWeb(Environment environment) {
        return new WebConfig(
                environment.optional("HOST", "127.0.0.1"), environment.optionalInt("PORT", 8080, 1, 65_535));
    }

    private static AdminConfig readAdmin(Environment environment) {
        String text = environment.required("ADMIN_PASSWORD_HASH");
        boolean secureCookie = environment.optionalBoolean("COOKIE_SECURE", true);
        PasswordHash hash = null;
        try {
            hash = text.isEmpty() ? null : PasswordHash.parse(text);
        } catch (IllegalArgumentException e) {
            environment.addProblem("ADMIN_PASSWORD_HASH is not valid; create it with the hash-password command");
        }
        return new AdminConfig(hash, secureCookie);
    }
}
