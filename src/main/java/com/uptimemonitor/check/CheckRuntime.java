package com.uptimemonitor.check;

import com.uptimemonitor.net.TargetPolicy;
import java.time.Clock;

/** Runs the checks until the process ends. */
public final class CheckRuntime {

    private CheckRuntime() {
    }

    /** Starts the checks. When the process ends, the resources are closed after the last check. */
    public static void start(DueMonitors dueMonitors, ResultListener listener, TargetPolicy policy,
            Runnable... closeAfterwards) {
        HttpChecker checker = new HttpChecker(Clock.systemUTC());
        CheckScheduler scheduler = new CheckScheduler(
                dueMonitors, new GuardedChecker(checker, policy, Clock.systemUTC()), listener);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            scheduler.close();
            checker.close();
            for (Runnable close : closeAfterwards) {
                close.run();
            }
        }, "shutdown"));
        scheduler.start();
    }
}
