package com.uptimemonitor.check;

import com.uptimemonitor.monitor.Monitor;

/** Checks one site. */
@FunctionalInterface
public interface Checker {

    /**
     * Checks the site and describes the outcome. Network errors are part of the result, not exceptions.
     *
     * @throws InterruptedException if the service is shutting down
     */
    CheckResult check(Monitor monitor) throws InterruptedException;
}
