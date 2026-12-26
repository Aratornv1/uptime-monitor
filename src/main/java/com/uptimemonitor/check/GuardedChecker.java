package com.uptimemonitor.check;

import com.uptimemonitor.monitor.Monitor;
import com.uptimemonitor.net.TargetPolicy;
import java.time.Clock;

/** Asks the policy before every check, because the address behind a name can change at any time. */
public final class GuardedChecker implements Checker {

    private final Checker next;
    private final TargetPolicy policy;
    private final Clock clock;

    public GuardedChecker(Checker next, TargetPolicy policy, Clock clock) {
        this.next = next;
        this.policy = policy;
        this.clock = clock;
    }

    @Override
    public CheckResult check(Monitor monitor) throws InterruptedException {
        return switch (policy.check(monitor.url().getHost())) {
            case ALLOWED -> next.check(monitor);
            case UNKNOWN_HOST -> CheckResult.failed(clock.instant(), CheckError.DNS_ERROR);
            case BLOCKED -> CheckResult.failed(clock.instant(), CheckError.BLOCKED_ADDRESS);
        };
    }
}
