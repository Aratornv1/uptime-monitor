package com.uptimemonitor.status;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class UptimeTest {

    @ParameterizedTest
    @CsvSource({"10, 10, 100", "0, 10, 0", "1, 3, 33.33", "99999, 100000, 99.99", "1, 2, 50"})
    void roundsDown(int successful, int total, String expected) {
        assertEquals(expected, Uptime.percent(successful, total).toPlainString());
    }

    @Test
    void isUnknownWithoutChecks() {
        assertTrue(new Uptime(List.of()).percent().isEmpty());
    }
}
