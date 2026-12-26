package com.uptimemonitor.check;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.time.ZoneOffset;

/** Keeps the single results and the daily numbers in agreement. */
public final class CheckHistory {

    private final CheckRepository checks;
    private final DailyStatsRepository dailyStats;

    public CheckHistory(CheckRepository checks, DailyStatsRepository dailyStats) {
        this.checks = checks;
        this.dailyStats = dailyStats;
    }

    /** Saves the result and counts it. Call it in a transaction. */
    public void save(Connection connection, long monitorId, CheckResult result) throws SQLException {
        checks.insert(connection, monitorId, result);
        dailyStats.add(connection, monitorId, result.checkedAt().atZone(ZoneOffset.UTC).toLocalDate(), result.success());
    }

    /** Returns the time of the first failure in a row of {@code failures} that ends with the given result. */
    public Instant startOfFailures(Connection connection, long monitorId, int failures, CheckResult last)
            throws SQLException {
        return checks.findOldestOfLatest(connection, monitorId, failures).orElse(last.checkedAt());
    }
}
