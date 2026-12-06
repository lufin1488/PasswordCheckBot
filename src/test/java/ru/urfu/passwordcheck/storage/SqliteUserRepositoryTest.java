package ru.urfu.passwordcheck.storage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class SqliteUserRepositoryTest {

    @TempDir
    Path tempDir;

    private Path databasePath;
    private UserRepository repository;

    @BeforeEach
    void setUp() throws StorageException {
        databasePath = tempDir.resolve("test.db");

        Database database = new Database(databasePath);
        repository = new SqliteUserRepository(database);
    }

    @Test
    void returnsEmptyForUnknownUser() throws StorageException {
        assertTrue(repository.find(123L).isEmpty());
    }

    @Test
    void registersNewUser() throws StorageException {
        User user = repository.register(123L);

        assertEquals(123L, user.id());
        assertTrue(user.notificationsEnabled());
        assertNotNull(user.registeredAt());
    }

    @Test
    void findsRegisteredUser() throws StorageException {
        User registered = repository.register(123L);

        User found = repository.find(123L).orElseThrow();

        assertEquals(registered, found);
    }

    @Test
    void repeatedRegistrationPreservesUser()
            throws StorageException {

        User first = repository.register(123L);
        User second = repository.register(123L);

        assertEquals(first, second);
    }

    @Test
    void disablesNotifications() throws StorageException {
        repository.register(123L);

        repository.setNotifications(123L, false);

        User user = repository.find(123L).orElseThrow();

        assertFalse(user.notificationsEnabled());
    }

    @Test
    void enablesNotifications() throws StorageException {
        repository.register(123L);
        repository.setNotifications(123L, false);

        repository.setNotifications(123L, true);

        User user = repository.find(123L).orElseThrow();

        assertTrue(user.notificationsEnabled());
    }

    @Test
    void repeatedRegistrationPreservesSettings()
            throws StorageException {

        repository.register(123L);
        repository.setNotifications(123L, false);

        User user = repository.register(123L);

        assertFalse(user.notificationsEnabled());
    }

    @Test
    void keepsUsersIndependent() throws StorageException {
        repository.register(123L);
        repository.register(456L);

        repository.setNotifications(123L, false);

        assertFalse(repository.find(123L)
                .orElseThrow().notificationsEnabled());

        assertTrue(repository.find(456L)
                .orElseThrow().notificationsEnabled());
    }

    @Test
    void preservesUserAfterReopeningDatabase()
            throws StorageException {

        repository.register(123L);
        repository.setNotifications(123L, false);

        User expected = repository.find(123L).orElseThrow();

        Database reopened = new Database(databasePath);
        UserRepository newRepository =
                new SqliteUserRepository(reopened);

        assertEquals(expected,
                newRepository.find(123L).orElseThrow());
    }
}