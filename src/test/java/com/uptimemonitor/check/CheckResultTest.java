package com.uptimemonitor.check;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.OptionalInt;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CheckResultTest {

    private static final Instant NOW = Instant.parse("2026-12-26T10:00:00Z");
    private static final Duration FAST = Duration.ofMillis(120);

    @ParameterizedTest
    @ValueSource(ints = {200, 204, 301, 399})
    void treatsCodesFrom200To399AsSuccess(int statusCode) {
        assertTrue(CheckResult.answered(NOW, statusCode, FAST).success());
    }

    @ParameterizedTest
    @ValueSource(ints = {199, 400, 404, 500, 503})
    void treatsOtherCodesAsFailure(int statusCode) {
        CheckResult result = CheckResult.answered(NOW, statusCode, FAST);

        assertFalse(result.success());
        assertEquals(Optional.of(CheckError.HTTP_STATUS), result.error());
        assertEquals(OptionalInt.of(statusCode), result.statusCode());
    }

    @Test
    void hasNoResponseDataWhenTheSiteDidNotAnswer() {
        CheckResult result = CheckResult.failed(NOW, CheckError.TIMEOUT);

        assertFalse(result.success());
        assertTrue(result.statusCode().isEmpty());
        assertTrue(result.responseTime().isEmpty());
    }

    @Test
    void rejectsContradictoryData() {
        assertThrows(IllegalArgumentException.class,
                () -> new CheckResult(NOW, OptionalInt.empty(), Optional.empty(), Optional.empty()));
        assertThrows(IllegalArgumentException.class,
                () -> new CheckResult(NOW, OptionalInt.of(200), Optional.empty(), Optional.empty()));
    }
}
