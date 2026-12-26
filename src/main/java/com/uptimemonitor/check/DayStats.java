package com.uptimemonitor.check;

import java.time.LocalDate;

/** The number of all checks and successful checks on one day in UTC. */
public record DayStats(LocalDate day, int total, int successful) {

    public int failed() {
        return total - successful;
    }
}
