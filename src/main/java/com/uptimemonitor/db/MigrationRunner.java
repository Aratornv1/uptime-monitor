package com.uptimemonitor.db;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Brings the database structure up to date. */
public final class MigrationRunner {

    /** Any fixed number works, as long as no other lock in this database uses it. */
    private static final long LOCK_ID = 7_283_641_905L;

    private static final Logger LOG = System.getLogger(MigrationRunner.class.getName());

    private final Database database;
    private final List<Migration> migrations;

    public MigrationRunner(Database database) {
        this(database, Migrations.load());
    }

    MigrationRunner(Database database, List<Migration> migrations) {
        this.database = database;
        this.migrations = migrations;
    }

    /**
     * Applies the migrations that are missing and returns their number.
     *
     * @throws DatabaseException if a migration fails; its changes are rolled back
     */
    public int run() {
        return database.withConnection(connection -> {
            // The lock belongs to the connection. Another copy of the service waits here.
            execute(connection, "SELECT pg_advisory_lock(" + LOCK_ID + ")");
            try {
                return applyMissing(connection);
            } finally {
                execute(connection, "SELECT pg_advisory_unlock(" + LOCK_ID + ")");
            }
        });
    }

    private int applyMissing(Connection connection) throws SQLException {
        execute(connection, """
                CREATE TABLE IF NOT EXISTS schema_migrations (
                    version    integer     PRIMARY KEY,
                    name       text        NOT NULL,
                    applied_at timestamptz NOT NULL DEFAULT now()
                )
                """);
        Set<Integer> applied = findApplied(connection);
        int count = 0;
        for (Migration migration : migrations) {
            if (!applied.contains(migration.version())) {
                apply(connection, migration);
                count++;
            }
        }
        return count;
    }

    private static void apply(Connection connection, Migration migration) {
        try {
            Database.inTransaction(connection, _ -> {
                execute(connection, migration.sql());
                try (PreparedStatement insert = connection.prepareStatement(
                        "INSERT INTO schema_migrations (version, name) VALUES (?, ?)")) {
                    insert.setInt(1, migration.version());
                    insert.setString(2, migration.name());
                    return insert.executeUpdate();
                }
            });
        } catch (SQLException e) {
            throw new DatabaseException("Migration " + migration.name() + " failed: " + e.getMessage(), e);
        }
        LOG.log(Level.INFO, "Applied migration " + migration.name());
    }

    private static Set<Integer> findApplied(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
                ResultSet rows = statement.executeQuery("SELECT version FROM schema_migrations")) {
            Set<Integer> versions = new HashSet<>();
            while (rows.next()) {
                versions.add(rows.getInt("version"));
            }
            return versions;
        }
    }

    private static void execute(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }
}
