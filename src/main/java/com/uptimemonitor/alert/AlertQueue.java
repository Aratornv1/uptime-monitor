package com.uptimemonitor.alert;

import java.time.Duration;
import java.util.List;

/** The alerts that wait to be sent. */
public interface AlertQueue {

    /** Takes up to {@code limit} alerts that are due, so that no other worker sends them now. */
    List<PendingAlert> claim(int limit);

    void markSent(long id);

    void markFailed(long id, Duration delay, String error);
}
