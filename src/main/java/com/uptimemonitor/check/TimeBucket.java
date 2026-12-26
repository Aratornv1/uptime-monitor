package com.uptimemonitor.check;

import java.time.Instant;
import java.util.OptionalInt;

/**
 * The checks of one period of time.
 *
 * @param averageMillis the average response time of successful checks, if there was one
 */
public record TimeBucket(Instant start, OptionalInt averageMillis, int failed, int total) {
}
