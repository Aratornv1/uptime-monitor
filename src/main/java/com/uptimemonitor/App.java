package com.uptimemonitor;

import com.uptimemonitor.check.CheckError;
import com.uptimemonitor.check.CheckRepository;
import com.uptimemonitor.check.CheckResult;
import com.uptimemonitor.check.CheckScheduler;
import com.uptimemonitor.check.DueMonitors;
import com.uptimemonitor.check.HttpChecker;
import com.uptimemonitor.check.InMemoryDueMonitors;
import com.uptimemonitor.check.ResultListener;
import com.uptimemonitor.config.Config;
import com.uptimemonitor.config.ConfigException;
import com.uptimemonitor.db.Database;
import com.uptimemonitor.db.DatabaseException;
import com.uptimemonitor.db.MigrationRunner;
import com.uptimemonitor.monitor.Monitor;
import com.uptimemonitor.monitor.MonitorRepository;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.net.URI;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

/**
 * Starts the service. With URLs as arguments, it only checks them and prints the results, without a
 * database.
 */
public final class App {

    static {
        // The default format depends on the language of the computer and uses two lines.
        System.setProperty("java.util.logging.SimpleFormatter.format", "%1$tFT%1$tT%1$tz %4$s %3$s: %5$s%6$s%n");
    }

    private static final Logger LOG = System.getLogger(App.class.getName());

    private App() {
    }

    public static void main(String[] args) {
        try {
            if (args.length == 0) {
                runService();
            } else {
                checkFromCommandLine(parseMonitors(args));
            }
        } catch (ConfigException | IllegalArgumentException e) {
            System.err.println(e.getMessage());
            System.exit(2);
        } catch (DatabaseException e) {
            System.err.println(e.getMessage());
            System.exit(1);
        }
    }

    private static void runService() {
        Config config = Config.from(System.getenv());
        Database database = Database.open(config);
        new MigrationRunner(database).run();

        MonitorRepository monitors = new MonitorRepository();
        CheckRepository checks = new CheckRepository();
        startScheduler(
                limit -> database.withConnection(connection -> monitors.claimDue(connection, limit)),
                (monitor, result) -> database.withConnection(connection -> {
                    checks.insert(connection, monitor.id(), result);
                    return null;
                }),
                database::close);
        LOG.log(Level.INFO, "The service is running. Press Ctrl+C to stop.");
    }

    private static void checkFromCommandLine(List<Monitor> monitors) {
        System.out.println("Checking " + monitors.size() + " site(s) every "
                + Monitor.DEFAULT_INTERVAL.toSeconds() + " seconds. Press Ctrl+C to stop.");
        startScheduler(
                new InMemoryDueMonitors(monitors, Clock.systemUTC()),
                (monitor, result) -> System.out.println(format(monitor, result)),
                () -> { });
    }

    /** Starts the checks and stops them in the right order when the process ends. */
    private static void startScheduler(DueMonitors dueMonitors, ResultListener listener, Runnable afterStop) {
        HttpChecker checker = new HttpChecker(Clock.systemUTC());
        CheckScheduler scheduler = new CheckScheduler(dueMonitors, checker, listener);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            scheduler.close();
            checker.close();
            afterStop.run();
        }, "shutdown"));
        scheduler.start();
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
