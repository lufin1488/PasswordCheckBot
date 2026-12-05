package ru.urfu.passwordcheck.command.impl;

import org.junit.jupiter.api.Test;
import ru.urfu.passwordcheck.command.Request;
import ru.urfu.passwordcheck.command.Response;
import ru.urfu.passwordcheck.storage.StorageException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StartCommandTest {

    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final StartCommand command = new StartCommand(users);

    private Response start(long userId) {
        return command.execute(new Request(userId, "start", List.of()));
    }

    @Test
    void metadata() {
        assertEquals("start", command.name());
        assertEquals("/start", command.usage());
        assertFalse(command.description().isBlank());
        assertFalse(command.help().isBlank());
    }

    @Test
    void registersUser() throws StorageException {
        Response response = start(42L);

        assertTrue(users.find(42L).isPresent());
        assertTrue(response.text().contains("/services add"));
    }

    @Test
    void repeatedStartDoesNotDuplicateUser() {
        start(42L);
        start(42L);

        assertEquals(1, users.size());
    }

    @Test
    void differentUsersAreRegisteredSeparately() {
        start(1L);
        start(2L);

        assertEquals(2, users.size());
    }

    @Test
    void reportsStorageFailureWithoutDetails() {
        users.failing = true;

        Response response = start(42L);

        assertTrue(response.text().contains("Попробуйте позже"));
        assertFalse(response.text().contains("Хранилище недоступно"));
    }

    @Test
    void rejectsNullRepository() {
        assertThrows(NullPointerException.class, () -> new StartCommand(null));
    }
}