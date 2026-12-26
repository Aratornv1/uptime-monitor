package com.uptimemonitor.check;

import com.uptimemonitor.monitor.Monitor;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/** Keeps the schedule in memory. Every monitor is due immediately after the start. */
public final class InMemoryDueMonitors implements DueMonitors {

    private record Entry(Monitor monitor, Instant nextCheckAt) {
    }

    private final Clock clock;
    private final PriorityQueue<Entry> queue = new PriorityQueue<>(Comparator.comparing(Entry::nextCheckAt));

    public InMemoryDueMonitors(List<Monitor> monitors, Clock clock) {
        this.clock = clock;
        Instant now = clock.instant();
        monitors.forEach(monitor -> queue.add(new Entry(monitor, now)));
    }

    @Override
    public synchronized List<Monitor> claim(int limit) {
        Instant now = clock.instant();
        List<Monitor> claimed = new ArrayList<>();
        while (claimed.size() < limit && !queue.isEmpty() && !queue.peek().nextCheckAt().isAfter(now)) {
            Monitor monitor = queue.remove().monitor();
            queue.add(new Entry(monitor, now.plus(monitor.interval())));
            claimed.add(monitor);
        }
        return claimed;
    }
}
