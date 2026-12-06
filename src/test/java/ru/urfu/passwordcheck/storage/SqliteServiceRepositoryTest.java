package ru.urfu.passwordcheck.storage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ru.urfu.passwordcheck.crypto.CryptoException;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import ru.urfu.passwordcheck.crypto.Encryptor;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SqliteServiceRepositoryTest {

    @TempDir
    Path tempDir;

    private Path databasePath;
    private Database database;
    private ServiceRepository repository;

    private final Encryptor encryptor = new Encryptor() {

        @Override
        public String encrypt(String plaintext) {
            return new StringBuilder(plaintext)
                    .reverse().toString();
        }

        @Override
        public String decrypt(String ciphertext) {
            return new StringBuilder(ciphertext)
                    .reverse().toString();
        }
    };

    @BeforeEach
    void setUp() throws StorageException {
        databasePath = tempDir.resolve("test.db");
        database = new Database(databasePath);

        UserRepository users =
                new SqliteUserRepository(database);

        users.register(123L);
        users.register(456L);

        repository = new SqliteServiceRepository(
                database, encryptor);
    }

    @Test
    void returnsEmptyList() throws StorageException {
        assertTrue(repository.findByOwner(123L).isEmpty());
    }

    @Test
    void addsService() throws StorageException {
        assertTrue(repository.add(123L, "Google"));

        List<TrackedService> services =
                repository.findByOwner(123L);

        assertEquals(1, services.size());
        assertEquals("Google", services.get(0).name());
        assertEquals(123L, services.get(0).ownerId());
        assertNotNull(services.get(0).addedAt());
    }

    @Test
    void preventsDuplicates() throws StorageException {
        assertTrue(repository.add(123L, "Google"));
        assertFalse(repository.add(123L, "Google"));

        assertEquals(1,
                repository.findByOwner(123L).size());
    }

    @Test
    void addsMultipleServices() throws StorageException {
        repository.add(123L, "Google");
        repository.add(123L, "Telegram");

        assertEquals(2,
                repository.findByOwner(123L).size());
    }

    @Test
    void removesExistingService() throws StorageException {
        repository.add(123L, "Google");

        assertTrue(repository.remove(123L, "Google"));
        assertTrue(repository.findByOwner(123L).isEmpty());
    }

    @Test
    void returnsFalseWhenServiceDoesNotExist()
            throws StorageException {

        assertFalse(repository.remove(123L, "Google"));
    }

    @Test
    void keepsUsersIndependent() throws StorageException {
        repository.add(123L, "Google");
        repository.add(456L, "Telegram");

        assertEquals("Google",
                repository.findByOwner(123L).get(0).name());

        assertEquals("Telegram",
                repository.findByOwner(456L).get(0).name());
    }

    @Test
    void allowsSameServiceForDifferentUsers()
            throws StorageException {

        assertTrue(repository.add(123L, "Google"));
        assertTrue(repository.add(456L, "Google"));
    }

    @Test
    void cannotRemoveAnotherUsersService()
            throws StorageException {

        repository.add(123L, "Google");

        assertFalse(repository.remove(456L, "Google"));

        assertEquals(1,
                repository.findByOwner(123L).size());
    }

    @Test
    void storesEncryptedName() throws Exception {
        repository.add(123L, "Google");

        try (Connection connection = database.openConnection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(
                     "SELECT encrypted_name FROM tracked_services")) {

            assertTrue(result.next());

            String storedName =
                    result.getString("encrypted_name");

            assertNotEquals("Google", storedName);
            assertEquals(encryptor.encrypt("Google"), storedName);
        }
    }

    @Test
    void preservesServicesAfterReopeningDatabase()
            throws StorageException {

        repository.add(123L, "Google");

        List<TrackedService> expected =
                repository.findByOwner(123L);

        Database reopened = new Database(databasePath);

        ServiceRepository newRepository =
                new SqliteServiceRepository(reopened, encryptor);

        assertEquals(expected,
                newRepository.findByOwner(123L));
    }

    @Test
    void rejectsServiceForUnknownUser() {
        assertThrows(StorageException.class, () ->
                repository.add(999L, "Google"));
    }

    @Test
    void supportsUnicodeNames() throws StorageException {
        repository.add(123L, "Яндекс Почта");

        assertEquals("Яндекс Почта",
                repository.findByOwner(123L).get(0).name());
    }
    @Test
    void preventsConcurrentDuplicates() throws Exception {
        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch start = new CountDownLatch(1);

        try {
            Future<Boolean> first = executor.submit(() -> {
                start.await();
                return repository.add(123L, "Google");
            });

            Future<Boolean> second = executor.submit(() -> {
                start.await();
                return repository.add(123L, "Google");
            });

            start.countDown();

            boolean firstResult = first.get(10, TimeUnit.SECONDS);
            boolean secondResult = second.get(10, TimeUnit.SECONDS);

            assertNotEquals(firstResult, secondResult);

            assertEquals(1,
                    repository.findByOwner(123L).size());

        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void handlesEncryptionFailure() throws StorageException {
        Encryptor failingEncryptor = new Encryptor() {

            @Override
            public String encrypt(String plaintext)
                    throws CryptoException {

                throw new CryptoException("Ошибка шифрования");
            }

            @Override
            public String decrypt(String ciphertext) {
                return ciphertext;
            }
        };

        ServiceRepository failingRepository =
                new SqliteServiceRepository(
                        database, failingEncryptor);

        StorageException exception = assertThrows(
                StorageException.class,
                () -> failingRepository.add(123L, "Google"));

        assertInstanceOf(
                CryptoException.class, exception.getCause());

        assertTrue(repository.findByOwner(123L).isEmpty());

        assertTrue(repository.add(123L, "Google"));
    }

    @Test
    void handlesDecryptionFailure() throws StorageException {
        repository.add(123L, "Google");

        Encryptor failingEncryptor = new Encryptor() {

            @Override
            public String encrypt(String plaintext) {
                return plaintext;
            }

            @Override
            public String decrypt(String ciphertext)
                    throws CryptoException {

                throw new CryptoException("Ошибка расшифровки");
            }
        };

        ServiceRepository failingRepository =
                new SqliteServiceRepository(
                        database, failingEncryptor);

        StorageException exception = assertThrows(
                StorageException.class,
                () -> failingRepository.findByOwner(123L));

        assertInstanceOf(
                CryptoException.class, exception.getCause());

        assertThrows(StorageException.class,
                () -> failingRepository.remove(123L, "Google"));

        assertEquals(1,
                repository.findByOwner(123L).size());

        assertTrue(repository.remove(123L, "Google"));
    }
    @Test
    void rejectsBlankServiceName() {
        assertThrows(IllegalArgumentException.class,
                () -> repository.add(123L, "   "));
    }

    @Test
    void rejectsNullServiceName() {
        assertThrows(NullPointerException.class,
                () -> repository.add(123L, null));
    }
}