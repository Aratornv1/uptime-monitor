package com.uptimemonitor.incident;

import com.uptimemonitor.monitor.MonitorState;

/** The state after a check, and what must happen to the incident. */
record Transition(MonitorState state, IncidentAction action) {

    enum IncidentAction {
        NONE,
        OPEN,
        CLOSE
    }
}
