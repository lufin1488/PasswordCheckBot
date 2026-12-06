package ru.urfu.passwordcheck.storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class Database {

    private final String url;

    public Database(Path path) throws StorageException {
        Path absolutePath = path.toAbsolutePath();

        try {
            Files.createDirectories(absolutePath.getParent());
        } catch (IOException e) {
            throw new StorageException(
                    "Не удалось создать каталог базы данных", e);
        }

        this.url = "jdbc:sqlite:" + absolutePath;
        initialize();
    }

    public Connection openConnection() throws SQLException {
        Connection connection = DriverManager.getConnection(url);

        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            statement.execute("PRAGMA busy_timeout = 5000");
            return connection;
        } catch (SQLException e) {
            try {
                connection.close();
            } catch (SQLException closeException) {
                e.addSuppressed(closeException);
            }
            throw e;
        }
    }

    private void initialize() throws StorageException {
        try (Connection connection = openConnection();
             Statement statement = connection.createStatement()) {

            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS users (
                        id INTEGER PRIMARY KEY,
                        notifications_enabled INTEGER NOT NULL DEFAULT 1
                            CHECK (notifications_enabled IN (0, 1)),
                        registered_at TEXT NOT NULL
                    )
                    """);

            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS tracked_services (
                        id INTEGER PRIMARY KEY,
                        owner_id INTEGER NOT NULL,
                        encrypted_name TEXT NOT NULL,
                        added_at TEXT NOT NULL,
                        FOREIGN KEY (owner_id) REFERENCES users(id)
                            ON DELETE CASCADE
                    )
                    """);

            statement.executeUpdate("""
                    CREATE INDEX IF NOT EXISTS idx_services_owner
                    ON tracked_services(owner_id)
                    """);

        } catch (SQLException e) {
            throw new StorageException(
                    "Не удалось инициализировать базу данных", e);
        }
    }
}