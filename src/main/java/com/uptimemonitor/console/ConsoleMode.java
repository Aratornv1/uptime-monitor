package com.uptimemonitor.console;

import com.uptimemonitor.check.CheckError;
import com.uptimemonitor.check.CheckResult;
import com.uptimemonitor.check.CheckRuntime;
import com.uptimemonitor.check.InMemoryDueMonitors;
import com.uptimemonitor.monitor.Monitor;
import com.uptimemonitor.net.TargetPolicy;
import com.uptimemonitor.runtime.Shutdown;
import java.net.URI;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

/** Checks the URLs from the command line and prints the results. It does not need a database. */
public final class ConsoleMode {

    private ConsoleMode() {
    }

    public static void start(String[] urls) {
        List<Monitor> monitors = parseMonitors(urls);
        System.out.println("Checking " + monitors.size() + " site(s) every "
                + Monitor.DEFAULT_INTERVAL.toSeconds() + " seconds. Press Ctrl+C to stop.");
        Shutdown.onExit(CheckRuntime.start(
                new InMemoryDueMonitors(monitors, Clock.systemUTC()),
                (monitor, result) -> System.out.println(format(monitor, result)),
                TargetPolicy.ALLOW_ALL));
    }

    static List<Monitor> parseMonitors(String[] urls) {
        List<Monitor> monitors = new ArrayList<>();
        for (String url : urls) {
            try {
                URI uri = URI.create(url);
                String name = uri.getHost() == null ? url : uri.getHost();
                monitors.add(Monitor.withDefaults(monitors.size() + 1L, name, uri));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Invalid URL \"" + url + "\": " + e.getMessage(), e);
            }
        }
        return monitors;
    }

    static String format(Monitor monitor, CheckResult result) {
        String outcome = result.success() ? "OK  " : "FAIL";
        String details = result.statusCode().isPresent()
                ? result.statusCode().getAsInt() + " in " + result.responseTime().orElseThrow().toMillis() + " ms"
                : result.error().map(CheckError::name).orElseThrow();
        return result.checkedAt() + " " + outcome + " " + monitor.name() + " " + details;
    }
}
