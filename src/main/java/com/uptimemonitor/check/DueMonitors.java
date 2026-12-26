package com.uptimemonitor.check;

import com.uptimemonitor.monitor.Monitor;
import java.util.List;

/** Decides which monitors must be checked now. */
@FunctionalInterface
public interface DueMonitors {

    /**
     * Returns at most {@code limit} monitors that are due and plans their next check, so the same
     * check is never returned twice.
     */
    List<Monitor> claim(int limit);
}
