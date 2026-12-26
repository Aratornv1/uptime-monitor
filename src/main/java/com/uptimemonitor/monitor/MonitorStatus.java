package com.uptimemonitor.monitor;

/** What the service currently knows about a site. */
public enum MonitorStatus {
    /** No check has decided the status yet. */
    PENDING,
    UP,
    DOWN
}
