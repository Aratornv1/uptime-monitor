package com.uptimemonitor;

import com.uptimemonitor.auth.HashPasswordCommand;
import com.uptimemonitor.config.Config;
import com.uptimemonitor.config.ConfigException;
import com.uptimemonitor.console.ConsoleMode;
import com.uptimemonitor.db.DatabaseException;
import java.io.UncheckedIOException;

/** Starts the service. Arguments select another mode: {@code hash-password} or a list of URLs. */
public final class App {

    static {
        // The default format depends on the language of the computer and uses two lines.
        System.setProperty("java.util.logging.SimpleFormatter.format", "%1$tFT%1$tT%1$tz %4$s %3$s: %5$s%6$s%n");
    }

    private App() {
    }

    public static void main(String[] args) {
        try {
            if (args.length == 0) {
                Service.start(Config.from(System.getenv()));
            } else if (args[0].equals(HashPasswordCommand.NAME)) {
                HashPasswordCommand.run();
            } else {
                ConsoleMode.start(args);
            }
        } catch (ConfigException | IllegalArgumentException e) {
            exit(2, e);
        } catch (DatabaseException | UncheckedIOException e) {
            exit(1, e);
        }
    }

    private static void exit(int code, RuntimeException error) {
        System.err.println(error.getMessage());
        System.exit(code);
    }
}
