package com.uptimemonitor.db;

import com.uptimemonitor.config.Config;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.pool.HikariPool.PoolInitializationException;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;

/** Gives out database connections and manages transactions. */
public final class Database implements AutoCloseable {

    /** Work that needs a connection. */
    @FunctionalInterface
    public interface SqlFunction<T> {
        T apply(Connection connection) throws SQLException;
    }

    private static final int MAX_CONNECTIONS = 10;
    private static final Duration CONNECTION_TIMEOUT = Duration.ofSeconds(10);

    private final HikariDataSource dataSource;

    private Database(HikariDataSource dataSource) {
        this.dataSource = dataSource;
    }

    /**
     * Opens the connection pool.
     *
     * @throws DatabaseException if the database is not available
     */
    public static Database open(Config config) {
        HikariConfig hikari = new HikariConfig();
        hikari.setPoolName("database");
        hikari.setJdbcUrl(config.databaseUrl());
        hikari.setUsername(config.databaseUser());
        hikari.setPassword(config.databasePassword());
        hikari.setMaximumPoolSize(MAX_CONNECTIONS);
        hikari.setConnectionTimeout(CONNECTION_TIMEOUT.toMillis());
        try {
            return new Database(new HikariDataSource(hikari));
        } catch (PoolInitializationException e) {
            throw new DatabaseException("Could not connect to the database: " + rootMessage(e), e);
        }
    }

    /** Runs the work outside a transaction. Every statement is saved immediately. */
    public <T> T withConnection(SqlFunction<T> work) {
        try (Connection connection = dataSource.getConnection()) {
            return work.apply(connection);
        } catch (SQLException e) {
            throw new DatabaseException("Database operation failed: " + e.getMessage(), e);
        }
    }

    /** Runs the work in one transaction. Any exception cancels all changes. */
    public <T> T inTransaction(SqlFunction<T> work) {
        return withConnection(connection -> inTransaction(connection, work));
    }

    static <T> T inTransaction(Connection connection, SqlFunction<T> work) throws SQLException {
        connection.setAutoCommit(false);
        try {
            T result = work.apply(connection);
            connection.commit();
            return result;
        } catch (SQLException | RuntimeException | Error e) {
            try {
                connection.rollback();
            } catch (SQLException rollbackError) {
                e.addSuppressed(rollbackError);
            }
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    @Override
    public void close() {
        dataSource.close();
    }

    private static String rootMessage(Throwable error) {
        Throwable root = error;
        while (root.getCause() != null) {
            root = root.getCause();
        }
        return root.getMessage();
    }
}
