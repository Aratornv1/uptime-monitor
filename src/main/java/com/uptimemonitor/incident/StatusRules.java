package com.uptimemonitor.incident;

import com.uptimemonitor.incident.Transition.IncidentAction;
import com.uptimemonitor.monitor.MonitorState;
import com.uptimemonitor.monitor.MonitorStatus;

/** Decides how a check changes the status of a monitor. The rules are in docs/architecture.md. */
final class StatusRules {

    private StatusRules() {
    }

    static Transition apply(MonitorState state, boolean success, int failureThreshold) {
        boolean wasDown = state.status() == MonitorStatus.DOWN;
        if (success) {
            return new Transition(
                    new MonitorState(MonitorStatus.UP, 0),
                    wasDown ? IncidentAction.CLOSE : IncidentAction.NONE);
        }

        int failures = state.consecutiveFailures() + 1;
        if (!wasDown && failures >= failureThreshold) {
            return new Transition(new MonitorState(MonitorStatus.DOWN, failures), IncidentAction.OPEN);
        }
        return new Transition(new MonitorState(state.status(), failures), IncidentAction.NONE);
    }
}
