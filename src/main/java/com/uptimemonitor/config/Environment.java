package com.uptimemonitor.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Reads environment variables and collects every problem, so the user can fix them all at once. */
final class Environment {

    private final Map<String, String> values;
    private final List<String> problems = new ArrayList<>();

    Environment(Map<String, String> values) {
        this.values = values;
    }

    String required(String name) {
        String value = optional(name, "");
        if (value.isEmpty()) {
            addProblem(name + " is not set");
        }
        return value;
    }

    String optional(String name, String defaultValue) {
        String value = values.get(name);
        return value == null || value.isBlank() ? defaultValue : value;
    }

    int optionalInt(String name, int defaultValue, int min, int max) {
        String value = optional(name, Integer.toString(defaultValue));
        try {
            int number = Integer.parseInt(value);
            if (number >= min && number <= max) {
                return number;
            }
        } catch (NumberFormatException e) {
            // Reported below together with numbers outside the range.
        }
        addProblem(name + " must be a number from " + min + " to " + max);
        return defaultValue;
    }

    void addProblem(String problem) {
        problems.add(problem);
    }

    /** @throws ConfigException if any problem was found */
    void check() {
        if (!problems.isEmpty()) {
            throw new ConfigException("Invalid configuration:\n- " + String.join("\n- ", problems));
        }
    }
}
