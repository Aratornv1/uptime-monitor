package com.uptimemonitor;

import com.uptimemonitor.check.CheckError;
import com.uptimemonitor.check.CheckResult;
import com.uptimemonitor.check.CheckScheduler;
import com.uptimemonitor.check.HttpChecker;
import com.uptimemonitor.check.InMemoryDueMonitors;
import com.uptimemonitor.monitor.Monitor;
import java.net.URI;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

/** Starts the service. For now, it checks the URLs from the command line and prints the results. */
public final class App {

    private App() {
    }

    public static void main(String[] args) {
        List<Monitor> monitors;
        try {
            monitors = parseMonitors(args);
        } catch (IllegalArgumentException e) {
            System.err.println(e.getMessage());
            System.exit(2);
            return;
        }

        Clock clock = Clock.systemUTC();
        HttpChecker checker = new HttpChecker(clock);
        CheckScheduler scheduler = new CheckScheduler(
                new InMemoryDueMonitors(monitors, clock),
                checker,
                (monitor, result) -> System.out.println(format(monitor, result)));

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            scheduler.close();
            checker.close();
        }, "shutdown"));

        System.out.println("Checking " + monitors.size() + " site(s) every "
                + Monitor.DEFAULT_INTERVAL.toSeconds() + " seconds. Press Ctrl+C to stop.");
        scheduler.start();
    }

    static List<Monitor> parseMonitors(String[] urls) {
        if (urls.length == 0) {
            throw new IllegalArgumentException("Usage: java -jar uptime-monitor.jar <url> [<url> ...]");
        }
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
