package com.uptimemonitor.monitor;

/** The values that decide how a new result changes a monitor. */
public record LockedMonitor(MonitorState state, int failureThreshold) {
}
