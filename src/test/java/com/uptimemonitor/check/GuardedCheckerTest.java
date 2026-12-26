package com.uptimemonitor.check;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.uptimemonitor.monitor.Monitor;
import com.uptimemonitor.net.TargetPolicy.Verdict;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GuardedCheckerTest {

    private static final Instant NOW = Instant.parse("2026-12-26T10:00:00Z");

    @ParameterizedTest
    @CsvSource({"BLOCKED, BLOCKED_ADDRESS", "UNKNOWN_HOST, DNS_ERROR", "ALLOWED,"})
    void sendsARequestOnlyToAllowedHosts(Verdict verdict, CheckError expected) throws InterruptedException {
        Checker network = _ -> CheckResult.answered(NOW, 200, Duration.ZERO);
        Checker guarded = new GuardedChecker(network, _ -> verdict, Clock.fixed(NOW, ZoneOffset.UTC));

        CheckResult result = guarded.check(
                Monitor.withDefaults(1, "Example", URI.create("http://example.com")));

        assertEquals(Optional.ofNullable(expected), result.error());
    }
}
