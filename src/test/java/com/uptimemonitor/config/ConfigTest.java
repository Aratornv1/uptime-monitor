package com.uptimemonitor.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ConfigTest {

    private final Map<String, String> environment = new HashMap<>(Map.of(
            "DATABASE_URL", "jdbc:postgresql://localhost:54330/uptime",
            "DATABASE_USER", "uptime",
            "DATABASE_PASSWORD", "test-password"));

    @Test
    void readsTheEnvironment() {
        Config config = Config.from(environment);

        assertEquals("jdbc:postgresql://localhost:54330/uptime", config.database().url());
        assertEquals("uptime", config.database().user());
        assertEquals("test-password", config.database().password());
    }

    @Test
    void usesDefaultsForTheWebServer() {
        assertEquals(new WebConfig("127.0.0.1", 8080), Config.from(environment).web());

        environment.put("HOST", "0.0.0.0");
        environment.put("PORT", "9000");
        assertEquals(new WebConfig("0.0.0.0", 9000), Config.from(environment).web());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "65536", "http"})
    void rejectsAnInvalidPort(String port) {
        environment.put("PORT", port);

        ConfigException error = assertThrows(ConfigException.class, () -> Config.from(environment));
        assertTrue(error.getMessage().contains("PORT must be a number from 1 to 65535"));
    }

    @Test
    void namesEveryMissingVariable() {
        environment.remove("DATABASE_URL");
        environment.put("DATABASE_PASSWORD", " ");

        ConfigException error = assertThrows(ConfigException.class, () -> Config.from(environment));

        assertTrue(error.getMessage().contains("DATABASE_URL is not set"));
        assertTrue(error.getMessage().contains("DATABASE_PASSWORD is not set"));
        assertFalse(error.getMessage().contains("DATABASE_USER"));
    }

    @Test
    void rejectsAnotherDatabaseWithoutShowingTheUrl() {
        environment.put("DATABASE_URL", "jdbc:mysql://user:secret@localhost/uptime");

        ConfigException error = assertThrows(ConfigException.class, () -> Config.from(environment));

        assertTrue(error.getMessage().contains("DATABASE_URL must start with"));
        assertFalse(error.getMessage().contains("secret"));
    }

    @Test
    void hidesValuesInToString() {
        assertFalse(Config.from(environment).toString().contains("test-password"));
    }
}
