package com.uptimemonitor;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class AppTest {

    @Test
    void startMessageNamesTheJavaVersion() {
        assertEquals("Uptime Monitor is starting on Java 25", App.startMessage());
    }
}
