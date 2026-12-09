package ru.urfu.passwordcheck.command;

import org.junit.jupiter.api.Test;

import org.junit.jupiter.api.io.TempDir;

import ru.urfu.passwordcheck.crypto.AesGcmEncryptor;
import ru.urfu.passwordcheck.storage.Database;
import ru.urfu.passwordcheck.storage.SqliteUserRepository;
import ru.urfu.passwordcheck.storage.SqliteServiceRepository;

import javax.crypto.KeyGenerator;
import java.nio.file.Path;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultCommandsTest {

    @TempDir
    Path tempDir;

    @Test
    void registryContainsAboutAuthorAndHelp() {
        CommandRegistry registry = DefaultCommands.createRegistry();

        assertTrue(registry.find("strength").isPresent());
        assertTrue(registry.find("about").isPresent());
        assertTrue(registry.find("author").isPresent());
        assertTrue(registry.find("help").isPresent());
    }

    @Test
    void helpListsAllDefaultCommands() {
        CommandRegistry registry = DefaultCommands.createRegistry();
        Command help = registry.find("help").orElseThrow();

        String text = help.execute(new Request(1L, "help", List.of())).text();

        assertTrue(text.contains("/strength"));
        assertTrue(text.contains("/about"));
        assertTrue(text.contains("/author"));
        assertTrue(text.contains("/help"));
    }
    private CommandRegistry createStorageRegistry() throws Exception {
        Database database = new Database(
                tempDir.resolve("test.db"));

        KeyGenerator generator = KeyGenerator.getInstance("AES");
        generator.init(256);

        AesGcmEncryptor encryptor =
                new AesGcmEncryptor(generator.generateKey());

        return DefaultCommands.createRegistry(
                new SqliteUserRepository(database),
                new SqliteServiceRepository(database, encryptor)
        );
    }

    @Test
    void registryContainsStorageCommands() throws Exception {
        CommandRegistry registry = createStorageRegistry();

        assertTrue(registry.find("start").isPresent());
        assertTrue(registry.find("services").isPresent());

        assertTrue(registry.find("gen").isPresent());
        assertTrue(registry.find("strength").isPresent());
        assertTrue(registry.find("about").isPresent());
        assertTrue(registry.find("author").isPresent());
        assertTrue(registry.find("help").isPresent());
    }

    @Test
    void helpListsStorageCommands() throws Exception {
        CommandRegistry registry = createStorageRegistry();

        Command help = registry.find("help").orElseThrow();

        String text = help.execute(
                new Request(1L, "help", List.of())
        ).text();

        assertTrue(text.contains("/start"));
        assertTrue(text.contains("/services"));
        assertTrue(text.contains("/gen"));
        assertTrue(text.contains("/strength"));
    }

    @Test
    void storageCommandsWorkWithDatabase() throws Exception {
        CommandRegistry registry = createStorageRegistry();

        Command start = registry.find("start").orElseThrow();
        Command services = registry.find("services").orElseThrow();

        String startResponse = start.execute(
                new Request(1L, "start", List.of())
        ).text();

        assertTrue(startResponse.contains("Привет"));

        String addResponse = services.execute(
                new Request(1L, "services",
                        List.of("add", "Google"))
        ).text();

        assertTrue(addResponse.contains("добавлен"));

        String listResponse = services.execute(
                new Request(1L, "services", List.of("list"))
        ).text();

        assertTrue(listResponse.contains("Google"));

        String removeResponse = services.execute(
                new Request(1L, "services",
                        List.of("remove", "Google"))
        ).text();

        assertTrue(removeResponse.contains("удалён"));

        String emptyResponse = services.execute(
                new Request(1L, "services", List.of("list"))
        ).text();

        assertTrue(emptyResponse.contains("Список сервисов пуст"));
    }
}
