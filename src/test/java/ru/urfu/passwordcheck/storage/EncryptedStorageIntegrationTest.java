package ru.urfu.passwordcheck.storage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ru.urfu.passwordcheck.crypto.AesGcmEncryptor;
import ru.urfu.passwordcheck.crypto.Encryptor;

import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

class EncryptedStorageIntegrationTest {

    @TempDir
    Path tempDir;

    private Path databasePath;
    private Database database;
    private SecretKey key;
    private ServiceRepository repository;

    @BeforeEach
    void setUp() throws Exception {
        databasePath = tempDir.resolve("test.db");

        KeyGenerator generator =
                KeyGenerator.getInstance("AES");

        generator.init(256);
        key = generator.generateKey();

        Encryptor encryptor = new AesGcmEncryptor(key);

        database = new Database(databasePath);

        UserRepository users =
                new SqliteUserRepository(database);

        users.register(123L);
        users.register(456L);

        repository = new SqliteServiceRepository(
                database, encryptor);
    }

    @Test
    void encryptsAndDecryptsService() throws Exception {
        assertTrue(repository.add(123L, "Госуслуги"));

        assertEquals("Госуслуги",
                repository.findByOwner(123L).get(0).name());
    }

    @Test
    void databaseDoesNotContainPlaintext() throws Exception {
        String name = "SecretServiceTest123";

        repository.add(123L, name);

        String databaseContent = new String(
                Files.readAllBytes(databasePath),
                StandardCharsets.ISO_8859_1);

        assertFalse(databaseContent.contains(name));
    }

    @Test
    void sameNamesProduceDifferentCiphertexts()
            throws Exception {

        repository.add(123L, "Google");
        repository.add(456L, "Google");

        try (Connection connection = database.openConnection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("""
                     SELECT encrypted_name
                     FROM tracked_services
                     ORDER BY id
                     """)) {

            assertTrue(result.next());
            String first = result.getString(1);

            assertTrue(result.next());
            String second = result.getString(1);

            assertNotEquals(first, second);
        }
    }

    @Test
    void preventsDuplicatesWithRealEncryption()
            throws Exception {

        assertTrue(repository.add(123L, "Google"));
        assertFalse(repository.add(123L, "Google"));

        assertEquals(1,
                repository.findByOwner(123L).size());
    }

    @Test
    void decryptsAfterReopeningDatabase()
            throws Exception {

        repository.add(123L, "Telegram");

        Database reopened = new Database(databasePath);

        Encryptor newEncryptor =
                new AesGcmEncryptor(key);

        ServiceRepository newRepository =
                new SqliteServiceRepository(
                        reopened, newEncryptor);

        assertEquals("Telegram",
                newRepository.findByOwner(123L).get(0).name());
    }

    @Test
    void rejectsIncorrectEncryptionKey()
            throws Exception {

        repository.add(123L, "Google");

        KeyGenerator generator =
                KeyGenerator.getInstance("AES");

        generator.init(256);

        Encryptor wrongEncryptor =
                new AesGcmEncryptor(generator.generateKey());

        ServiceRepository wrongRepository =
                new SqliteServiceRepository(
                        database, wrongEncryptor);

        assertThrows(StorageException.class,
                () -> wrongRepository.findByOwner(123L));
    }

    @Test
    void removesEncryptedService() throws Exception {
        repository.add(123L, "Google");

        assertTrue(repository.remove(123L, "Google"));

        assertTrue(repository.findByOwner(123L).isEmpty());
    }
}