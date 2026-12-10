package ru.urfu.passwordcheck.storage;

import ru.urfu.passwordcheck.crypto.CryptoException;
import ru.urfu.passwordcheck.crypto.Encryptor;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Хранилище сервисов в SQLite.
 *
 * <p>Названия лежат в базе только в зашифрованном виде. Одно и то же
 * название каждый раз шифруется по-разному, поэтому искать по нему
 * приходится после расшифровки сервисов пользователя.
 *
 * <p>Добавление и удаление идут в транзакции, так что одновременные
 * запросы не создают дублей.
 */
public class SqliteServiceRepository implements ServiceRepository {

    private final Database database;
    private final Encryptor encryptor;

    /**
     * Создаёт хранилище.
     *
     * @param database база данных
     * @param encryptor чем шифровать названия
     * @throws NullPointerException если база или шифратор {@code null}
     */
    public SqliteServiceRepository(
            Database database, Encryptor encryptor) {

        this.database = Objects.requireNonNull(database);
        this.encryptor = Objects.requireNonNull(encryptor);
    }

    @Override
    public List<TrackedService> findByOwner(long ownerId)
            throws StorageException {

        String sql = """
                SELECT encrypted_name, added_at
                FROM tracked_services
                WHERE owner_id = ?
                ORDER BY id
                """;

        List<TrackedService> services = new ArrayList<>();

        try (Connection connection = database.openConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, ownerId);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    String name = encryptor.decrypt(
                            result.getString("encrypted_name"));

                    Instant addedAt = Instant.parse(
                            result.getString("added_at"));

                    services.add(new TrackedService(
                            ownerId, name, addedAt));
                }
            }

            return services;

        } catch (SQLException | CryptoException e) {
            throw new StorageException(
                    "Не удалось получить список сервисов", e);
        }
    }

    @Override
    public boolean add(long ownerId, String name)
            throws StorageException {

        Objects.requireNonNull(name, "Название сервиса не должно быть null");

        if (name.isBlank()) {
            throw new IllegalArgumentException("Имя пустое");
        }
        String sql = """
                INSERT INTO tracked_services
                    (owner_id, encrypted_name, added_at)
                VALUES (?, ?, ?)
                """;

        try (Connection connection = database.openConnection();
             Statement transaction = connection.createStatement()) {

            transaction.execute("BEGIN IMMEDIATE");

            try {
                if (findServiceId(connection, ownerId, name) != null) {
                    transaction.execute("COMMIT");
                    return false;
                }

                String encryptedName = encryptor.encrypt(name);

                try (PreparedStatement statement =
                             connection.prepareStatement(sql)) {

                    statement.setLong(1, ownerId);
                    statement.setString(2, encryptedName);
                    statement.setString(3, Instant.now().toString());

                    statement.executeUpdate();
                }

                transaction.execute("COMMIT");
                return true;

            } catch (SQLException | CryptoException | RuntimeException e) {
                rollback(transaction, e);
                throw e;
            }

        } catch (SQLException | CryptoException e) {
            throw new StorageException(
                    "Не удалось добавить сервис", e);
        }
    }

    @Override
    public boolean remove(long ownerId, String name)
            throws StorageException {

        String sql = """
                DELETE FROM tracked_services
                WHERE id = ? AND owner_id = ?
                """;

        try (Connection connection = database.openConnection();
             Statement transaction = connection.createStatement()) {

            transaction.execute("BEGIN IMMEDIATE");

            try {
                Long serviceId =
                        findServiceId(connection, ownerId, name);

                if (serviceId == null) {
                    transaction.execute("COMMIT");
                    return false;
                }

                boolean removed;

                try (PreparedStatement statement =
                             connection.prepareStatement(sql)) {

                    statement.setLong(1, serviceId);
                    statement.setLong(2, ownerId);

                    removed = statement.executeUpdate() > 0;
                }

                transaction.execute("COMMIT");
                return removed;

            } catch (SQLException | CryptoException | RuntimeException e) {
                rollback(transaction, e);
                throw e;
            }

        } catch (SQLException | CryptoException e) {
            throw new StorageException(
                    "Не удалось удалить сервис", e);
        }
    }

    /**
     * Ищет сервис пользователя по названию.
     *
     * @param connection открытое соединение
     * @param ownerId id пользователя
     * @param name название сервиса
     * @return id записи или {@code null}, если не нашли
     * @throws SQLException если запрос не прошёл
     * @throws CryptoException если не получилось расшифровать название
     */
    private Long findServiceId(
            Connection connection, long ownerId, String name)
            throws SQLException, CryptoException {

        String sql = """
                SELECT id, encrypted_name
                FROM tracked_services
                WHERE owner_id = ?
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, ownerId);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    String decryptedName = encryptor.decrypt(
                            result.getString("encrypted_name"));

                    if (decryptedName.equals(name)) {
                        return result.getLong("id");
                    }
                }
            }
        }

        return null;
    }

    /**
     * Откатывает транзакцию. Если откат тоже упал, эта ошибка
     * прицепляется к исходной, чтобы её не потерять.
     *
     * @param transaction запрос с открытой транзакцией
     * @param original ошибка, из-за которой откатываем
     */
    private void rollback(Statement transaction, Exception original) {
        try {
            transaction.execute("ROLLBACK");
        } catch (SQLException e) {
            original.addSuppressed(e);
        }
    }
}
