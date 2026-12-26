package com.uptimemonitor.db;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class MigrationRunnerTest {

    private final Database database = TestDatabase.empty();

    @AfterEach
    void closeDatabase() {
        database.close();
    }

    @Test
    void createsAllTablesOnce() {
        assertEquals(Migrations.FILES.size(), new MigrationRunner(database).run());
        assertEquals(List.of("alerts", "checks", "daily_stats", "incidents", "monitors", "schema_migrations"), tables());

        assertEquals(0, new MigrationRunner(database).run());
    }

    @Test
    void rollsBackABrokenMigration() {
        List<Migration> migrations = List.of(
                new Migration(1, "001_good.sql", "CREATE TABLE good (id int)"),
                new Migration(2, "002_broken.sql", "CREATE TABLE half (id int); CREATE TABLE broken (id unknown_type);"));

        DatabaseException error =
                assertThrows(DatabaseException.class, () -> new MigrationRunner(database, migrations).run());

        assertTrue(error.getMessage().contains("002_broken.sql"));
        assertEquals(List.of("good", "schema_migrations"), tables());
    }

    @Test
    void twoCopiesOfTheServiceDoNotApplyTheSameMigration() throws Exception {
        try (ExecutorService threads = Executors.newFixedThreadPool(2)) {
            Future<Integer> first = threads.submit(() -> new MigrationRunner(database).run());
            Future<Integer> second = threads.submit(() -> new MigrationRunner(database).run());

            assertEquals(Migrations.FILES.size(), first.get() + second.get());
        }
    }

    @Test
    void theListContainsEveryFile() throws Exception {
        Path folder = Path.of(Migrations.class.getResource(Migrations.FOLDER).toURI());
        try (Stream<Path> files = Files.list(folder)) {
            assertEquals(files.map(file -> file.getFileName().toString()).sorted().toList(), Migrations.FILES);
        }
    }

    private List<String> tables() {
        return database.withConnection(connection -> {
            try (Statement statement = connection.createStatement();
                    ResultSet rows = statement.executeQuery(
                            "SELECT tablename FROM pg_tables WHERE schemaname = 'public' ORDER BY tablename")) {
                List<String> names = new ArrayList<>();
                while (rows.next()) {
                    names.add(rows.getString(1));
                }
                return names;
            }
        });
    }
}
