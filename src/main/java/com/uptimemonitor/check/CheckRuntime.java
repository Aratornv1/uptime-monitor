package com.uptimemonitor.check;

import com.uptimemonitor.net.TargetPolicy;
import java.time.Clock;

/** The running checks: the scheduler together with the HTTP client that it uses. */
public final class CheckRuntime implements AutoCloseable {

    private final HttpChecker checker;
    private final CheckScheduler scheduler;

    private CheckRuntime(HttpChecker checker, CheckScheduler scheduler) {
        this.checker = checker;
        this.scheduler = scheduler;
    }

    public static CheckRuntime start(DueMonitors dueMonitors, ResultListener listener, TargetPolicy policy) {
        HttpChecker checker = new HttpChecker(Clock.systemUTC());
        CheckScheduler scheduler = new CheckScheduler(
                dueMonitors, new GuardedChecker(checker, policy, Clock.systemUTC()), listener);
        scheduler.start();
        return new CheckRuntime(checker, scheduler);
    }

    /** Waits for the running checks, then closes the client. */
    @Override
    public void close() {
        scheduler.close();
        checker.close();
    }
}
