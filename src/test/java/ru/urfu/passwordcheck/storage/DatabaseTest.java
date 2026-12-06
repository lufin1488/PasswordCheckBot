package ru.urfu.passwordcheck.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseTest {

    @TempDir
    Path tempDir;

    @Test
    void createsDatabaseFile() throws StorageException {
        Path path = tempDir.resolve("test.db");

        new Database(path);

        assertTrue(Files.exists(path));
    }

    @Test
    void createsParentDirectories() throws StorageException {
        Path path = tempDir.resolve("data/test.db");

        new Database(path);

        assertTrue(Files.exists(path));
    }

    @Test
    void createsRequiredTables() throws Exception {
        Database database =
                new Database(tempDir.resolve("test.db"));

        try (Connection connection = database.openConnection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("""
                     SELECT COUNT(*)
                     FROM sqlite_master
                     WHERE type = 'table'
                     AND name IN ('users', 'tracked_services')
                     """)) {

            assertTrue(result.next());
            assertEquals(2, result.getInt(1));
        }
    }

    @Test
    void enablesForeignKeys() throws Exception {
        Database database =
                new Database(tempDir.resolve("test.db"));

        try (Connection connection = database.openConnection();
             Statement statement = connection.createStatement()) {

            assertThrows(SQLException.class, () ->
                    statement.executeUpdate("""
                            INSERT INTO tracked_services
                            (owner_id, encrypted_name, added_at)
                            VALUES (999, 'encrypted',
                                    '2026-12-06T00:00:00Z')
                            """));
        }
    }

    @Test
    void preservesDataAfterReinitialization() throws Exception {
        Path path = tempDir.resolve("test.db");
        Database database = new Database(path);

        try (Connection connection = database.openConnection();
             Statement statement = connection.createStatement()) {

            statement.executeUpdate("""
                    INSERT INTO users
                    (id, notifications_enabled, registered_at)
                    VALUES (123, 1, '2026-12-06T00:00:00Z')
                    """);
        }

        Database reopened = new Database(path);

        try (Connection connection = reopened.openConnection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(
                     "SELECT id FROM users WHERE id = 123")) {

            assertTrue(result.next());
            assertEquals(123L, result.getLong("id"));
        }
    }
}