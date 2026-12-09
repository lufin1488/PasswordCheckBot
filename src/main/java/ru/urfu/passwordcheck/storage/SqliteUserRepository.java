package ru.urfu.passwordcheck.storage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Хранилище пользователей в SQLite.
 */
public class SqliteUserRepository implements UserRepository {

    private final Database database;

    /**
     * Создаёт хранилище.
     *
     * @param database база данных
     * @throws NullPointerException если база {@code null}
     */
    public SqliteUserRepository(Database database) {
        this.database = Objects.requireNonNull(database);
    }

    @Override
    public Optional<User> find(long id) throws StorageException {
        String sql = """
                SELECT id, notifications_enabled, registered_at
                FROM users
                WHERE id = ?
                """;

        try (Connection connection = database.openConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, id);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return Optional.of(new User(
                            result.getLong("id"),
                            result.getBoolean("notifications_enabled"),
                            Instant.parse(
                                    result.getString("registered_at"))
                    ));
                }

                return Optional.empty();
            }

        } catch (SQLException e) {
            throw new StorageException(
                    "Не удалось найти пользователя", e);
        }
    }

    @Override
    public User register(long id) throws StorageException {
        String sql = """
                INSERT INTO users
                    (id, notifications_enabled, registered_at)
                VALUES (?, 1, ?)
                ON CONFLICT(id) DO NOTHING
                """;

        try (Connection connection = database.openConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, id);
            statement.setString(2, Instant.now().toString());

            statement.executeUpdate();

        } catch (SQLException e) {
            throw new StorageException(
                    "Не удалось зарегистрировать пользователя", e);
        }

        return find(id).orElseThrow(() ->
                new StorageException(
                        "Зарегистрированный пользователь не найден"));
    }

    @Override
    public void setNotifications(long id, boolean enabled)
            throws StorageException {

        String sql = """
                UPDATE users
                SET notifications_enabled = ?
                WHERE id = ?
                """;

        try (Connection connection = database.openConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setBoolean(1, enabled);
            statement.setLong(2, id);

            statement.executeUpdate();

        } catch (SQLException e) {
            throw new StorageException(
                    "Не удалось изменить настройки уведомлений", e);
        }
    }
}
