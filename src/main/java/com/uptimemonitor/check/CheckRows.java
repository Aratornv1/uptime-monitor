package com.uptimemonitor.check;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.OptionalInt;

/** Turns a row of the {@code checks} table into a result. */
public final class CheckRows {

    private CheckRows() {
    }

    /** Reads the columns {@code checked_at}, {@code status_code}, {@code response_time_ms}, and {@code error}. */
    public static CheckResult read(ResultSet rows) throws SQLException {
        // getObject returns null for an empty value. getInt would return 0.
        Integer statusCode = rows.getObject("status_code", Integer.class);
        Integer responseTime = rows.getObject("response_time_ms", Integer.class);
        return new CheckResult(
                rows.getObject("checked_at", OffsetDateTime.class).toInstant(),
                statusCode == null ? OptionalInt.empty() : OptionalInt.of(statusCode),
                Optional.ofNullable(responseTime).map(Duration::ofMillis),
                Optional.ofNullable(rows.getString("error")).map(CheckError::valueOf));
    }
}
