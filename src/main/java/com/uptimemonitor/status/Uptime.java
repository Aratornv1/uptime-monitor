package com.uptimemonitor.status;

import com.uptimemonitor.check.DayStats;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** The uptime of one monitor. Days without checks are missing from the list. */
public record Uptime(List<DayStats> days) {

    public Uptime {
        days = List.copyOf(days);
    }

    /** Returns the share of successful checks, or nothing if there were no checks. */
    public Optional<BigDecimal> percent() {
        long total = days.stream().mapToLong(DayStats::total).sum();
        long successful = days.stream().mapToLong(DayStats::successful).sum();
        return total == 0 ? Optional.empty() : Optional.of(percent(successful, total));
    }

    public Optional<DayStats> on(LocalDate day) {
        return days.stream().filter(stats -> stats.day().equals(day)).findFirst();
    }

    /** Rounds down, so a single failure never looks like 100%. */
    public static BigDecimal percent(long successful, long total) {
        return BigDecimal.valueOf(successful * 100)
                .divide(BigDecimal.valueOf(total), 2, RoundingMode.DOWN)
                .stripTrailingZeros();
    }
}
