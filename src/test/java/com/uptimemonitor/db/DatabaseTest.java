package com.uptimemonitor.db;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DatabaseTest {

    private final Database database = TestDatabase.empty();

    @BeforeEach
    void createTable() {
        database.withConnection(connection -> execute(connection, "CREATE TABLE numbers (n int)"));
    }

    @AfterEach
    void closeDatabase() {
        database.close();
    }

    @Test
    void savesACompletedTransaction() {
        database.inTransaction(connection -> execute(connection, "INSERT INTO numbers VALUES (1), (2)"));

        assertEquals(2, count());
    }

    @Test
    void cancelsAllChangesAfterAnException() {
        assertThrows(IllegalStateException.class, () -> database.inTransaction(connection -> {
            execute(connection, "INSERT INTO numbers VALUES (1)");
            throw new IllegalStateException("Expected by the test");
        }));

        assertEquals(0, count());
    }

    @Test
    void returnsConnectionsInTheirNormalMode() {
        database.inTransaction(connection -> execute(connection, "INSERT INTO numbers VALUES (1)"));

        assertTrue(database.withConnection(Connection::getAutoCommit));
    }

    private int count() {
        return database.withConnection(connection -> {
            try (Statement statement = connection.createStatement();
                    ResultSet rows = statement.executeQuery("SELECT count(*) FROM numbers")) {
                rows.next();
                return rows.getInt(1);
            }
        });
    }

    private static boolean execute(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            return statement.execute(sql);
        }
    }
}
