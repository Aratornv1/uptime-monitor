package com.uptimemonitor.monitor;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/** What the admin can do with monitors. The methods that change one return {@code false} if it is gone. */
public interface MonitorService {

    /** All monitors, and which of them are paused. */
    record Listing(List<Monitor> monitors, Set<Long> paused) {
    }

    Listing list();

    Optional<Monitor> find(long id);

    void create(Monitor monitor);

    boolean update(Monitor monitor);

    boolean pause(long id);

    boolean resume(long id);

    boolean delete(long id);
}
