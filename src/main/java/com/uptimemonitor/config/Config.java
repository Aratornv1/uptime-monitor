package com.uptimemonitor.config;

import java.util.Map;

/** The settings of the service, read from environment variables. */
public record Config(DatabaseConfig database, WebConfig web) {

    private static final String JDBC_PREFIX = "jdbc:postgresql:";

    /**
     * Reads the settings and reports every problem at once.
     *
     * @throws ConfigException if a variable is missing or invalid
     */
    public static Config from(Map<String, String> variables) {
        Environment environment = new Environment(variables);
        Config config = new Config(readDatabase(environment), readWeb(environment));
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
}
