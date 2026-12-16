package ru.urfu.passwordcheck.command;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ru.urfu.passwordcheck.crypto.AesGcmEncryptor;
import ru.urfu.passwordcheck.leak.LeakCheckResult;
import ru.urfu.passwordcheck.storage.Database;
import ru.urfu.passwordcheck.storage.SqliteUserRepository;
import ru.urfu.passwordcheck.storage.SqliteServiceRepository;

import javax.crypto.KeyGenerator;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DefaultCommandsLeakTest {

    @TempDir
    Path tempDir;

    private CommandRegistry registry;

    @BeforeEach
    void setUp() throws Exception {
        Database database = new Database(
                tempDir.resolve("test.db")
        );

        KeyGenerator generator = KeyGenerator.getInstance("AES");
        generator.init(256);

        AesGcmEncryptor encryptor =
                new AesGcmEncryptor(generator.generateKey());

        registry = DefaultCommands.createRegistry(
                new SqliteUserRepository(database),
                new SqliteServiceRepository(database, encryptor),
                password -> new LeakCheckResult(125L)
        );
    }

    @Test
    void registryContainsCheckCommand() {
        assertTrue(registry.find("check").isPresent());
    }

    @Test
    void registryPreservesExistingCommands() {
        for (String name : List.of(
                "start",
                "services",
                "gen",
                "strength",
                "about",
                "author",
                "help"
        )) {
            assertTrue(
                    registry.find(name).isPresent(),
                    "Отсутствует команда: " + name
            );
        }
    }

    @Test
    void helpListsCheckCommand() {
        Command help = registry.find("help").orElseThrow();

        String response = help.execute(
                new Request(1L, "help", List.of())
        ).text();

        assertTrue(response.contains("/check"));
    }

    @Test
    void registeredCheckCommandUsesProvidedChecker() {
        Command check = registry.find("check").orElseThrow();

        String response = check.execute(
                new Request(
                        1L,
                        "check",
                        List.of("test123")
                )
        ).text();

        assertTrue(response.contains(
                "Пароль обнаружен в базе утечек."
        ));

        assertTrue(response.contains(
                "Количество совпадений: 125"
        ));

        assertFalse(response.contains("test123"));
    }
}