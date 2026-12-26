package com.uptimemonitor.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The settings of the service, read from environment variables. */
public record Config(String databaseUrl, String databaseUser, String databasePassword) {

    private static final String JDBC_PREFIX = "jdbc:postgresql:";

    /**
     * Reads the settings and reports every problem at once.
     *
     * @throws ConfigException if a variable is missing or invalid
     */
    public static Config from(Map<String, String> environment) {
        List<String> problems = new ArrayList<>();
        String url = required(environment, "DATABASE_URL", problems);
        String user = required(environment, "DATABASE_USER", problems);
        String password = required(environment, "DATABASE_PASSWORD", problems);

        // The value is not repeated in the message because a JDBC URL can contain a password.
        if (!url.isEmpty() && !url.startsWith(JDBC_PREFIX)) {
            problems.add("DATABASE_URL must start with " + JDBC_PREFIX);
        }
        if (!problems.isEmpty()) {
            throw new ConfigException("Invalid configuration:\n- " + String.join("\n- ", problems));
        }
        return new Config(url, user, password);
    }

    private static String required(Map<String, String> environment, String name, List<String> problems) {
        String value = environment.get(name);
        if (value == null || value.isBlank()) {
            problems.add(name + " is not set");
            return "";
        }
        return value;
    }

    /** Hides the values, so a secret cannot reach the log by accident. */
    @Override
    public String toString() {
        return "Config[hidden]";
    }
}
