package com.uptimemonitor.check;

import com.uptimemonitor.monitor.Monitor;

/** Receives the result of every check. Several threads may call it at the same time. */
@FunctionalInterface
public interface ResultListener {

    void onResult(Monitor monitor, CheckResult result);
}
