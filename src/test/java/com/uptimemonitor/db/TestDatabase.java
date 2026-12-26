package com.uptimemonitor.db;

import com.uptimemonitor.config.Config;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Creates a separate database for each test in one shared PostgreSQL container. */
public final class TestDatabase {

    private static final String TEMPLATE = "migrated_template";
    private static final AtomicInteger COUNTER = new AtomicInteger();

    // Testcontainers removes the container when the tests end.
    private static final PostgreSQLContainer CONTAINER = new PostgreSQLContainer("postgres:18-alpine");

    static {
        CONTAINER.start();
        execute("CREATE DATABASE " + TEMPLATE);
        try (Database database = Database.open(config(TEMPLATE))) {
            new MigrationRunner(database).run();
        }
    }

    private TestDatabase() {
    }

    /** Opens a new database without tables. */
    public static Database empty() {
        return create("");
    }

    /** Opens a new database with all tables and no rows. */
    public static Database migrated() {
        return create(" TEMPLATE " + TEMPLATE);
    }

    private static Database create(String options) {
        String name = "test_" + COUNTER.incrementAndGet();
        execute("CREATE DATABASE " + name + options);
        return Database.open(config(name));
    }

    private static Config config(String databaseName) {
        return Config.from(Map.of(
                "DATABASE_URL", "jdbc:postgresql://" + CONTAINER.getHost() + ":"
                        + CONTAINER.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT) + "/" + databaseName,
                "DATABASE_USER", CONTAINER.getUsername(),
                "DATABASE_PASSWORD", CONTAINER.getPassword()));
    }

    private static void execute(String sql) {
        try (Connection connection = DriverManager.getConnection(
                CONTAINER.getJdbcUrl(), CONTAINER.getUsername(), CONTAINER.getPassword());
                Statement statement = connection.createStatement()) {
            statement.execute(sql);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }
}
