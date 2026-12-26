package com.uptimemonitor.db;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** The migrations of the service. Add every new file to the end of the list. */
final class Migrations {

    static final String FOLDER = "/db/migration/";

    static final List<String> FILES = List.of(
            "001_create_monitors.sql",
            "002_create_checks.sql",
            "003_create_incidents.sql",
            "004_create_alerts.sql",
            "005_create_daily_stats.sql",
            "006_index_check_time.sql",
            "007_index_failed_checks.sql");

    private Migrations() {
    }

    static List<Migration> load() {
        return FILES.stream().map(Migrations::load).toList();
    }

    private static Migration load(String file) {
        try (InputStream input = Migrations.class.getResourceAsStream(FOLDER + file)) {
            if (input == null) {
                throw new IllegalStateException("Migration file not found: " + file);
            }
            int version = Integer.parseInt(file.substring(0, file.indexOf('_')));
            return new Migration(version, file, new String(input.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
