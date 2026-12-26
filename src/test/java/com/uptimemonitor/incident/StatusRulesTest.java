package com.uptimemonitor.incident;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.uptimemonitor.incident.Transition.IncidentAction;
import com.uptimemonitor.monitor.MonitorState;
import com.uptimemonitor.monitor.MonitorStatus;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class StatusRulesTest {

    @ParameterizedTest(name = "{0} with {1} failures, success={2}, threshold={3} -> {4} with {5}, {6}")
    @CsvSource({
        // A successful check always leads to UP and resets the counter.
        "PENDING, 0, true,  2, UP,      0, NONE",
        "PENDING, 1, true,  2, UP,      0, NONE",
        "UP,      1, true,  2, UP,      0, NONE",
        "DOWN,    5, true,  2, UP,      0, CLOSE",
        // A failure below the threshold only increases the counter.
        "PENDING, 0, false, 2, PENDING, 1, NONE",
        "UP,      0, false, 2, UP,      1, NONE",
        // Reaching the threshold opens an incident.
        "PENDING, 1, false, 2, DOWN,    2, OPEN",
        "UP,      1, false, 2, DOWN,    2, OPEN",
        "UP,      0, false, 1, DOWN,    1, OPEN",
        // The admin lowered the threshold after several failures.
        "UP,      4, false, 2, DOWN,    5, OPEN",
        // More failures do not open a second incident.
        "DOWN,    2, false, 2, DOWN,    3, NONE",
        // The admin raised the threshold during an incident.
        "DOWN,    2, false, 9, DOWN,    3, NONE"
    })
    void appliesTheRules(MonitorStatus status, int failures, boolean success, int threshold,
            MonitorStatus newStatus, int newFailures, IncidentAction action) {
        Transition transition = StatusRules.apply(new MonitorState(status, failures), success, threshold);

        assertEquals(new Transition(new MonitorState(newStatus, newFailures), action), transition);
    }
}
