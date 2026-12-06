package ru.urfu.passwordcheck.command.impl;

import org.junit.jupiter.api.Test;
import ru.urfu.passwordcheck.command.Request;
import ru.urfu.passwordcheck.command.Response;
import ru.urfu.passwordcheck.storage.StorageException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ServicesCommandTest {

    private static final long USER = 42L;

    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final InMemoryServiceRepository services = new InMemoryServiceRepository();
    private final ServicesCommand command = new ServicesCommand(users, services);

    private Response run(long userId, String... args) {
        return command.execute(new Request(userId, "services", List.of(args)));
    }

    private Response run(String... args) {
        return run(USER, args);
    }

    // 1. Метаданные

    @Test
    void metadata() {
        assertEquals("services", command.name());
        assertTrue(command.usage().startsWith("/services"));
        assertFalse(command.description().isBlank());
        assertTrue(command.help().contains("/services add"));
    }

    // 2. add

    @Test
    void addsService() {
        Response response = run("add", "Госуслуги");

        assertTrue(services.contains(USER, "Госуслуги"));
        assertTrue(response.text().contains("добавлен"));
    }

    @Test
    void addsServiceWithSpacesInName() {
        run("add", "Яндекс", "Почта");

        assertTrue(services.contains(USER, "Яндекс Почта"));
    }

    @Test
    void addRegistersUserAutomatically() throws StorageException {
        run("add", "Госуслуги");

        assertTrue(users.find(USER).isPresent());
    }

    @Test
    void addingDuplicateIsReported() {
        run("add", "Госуслуги");

        Response response = run("add", "Госуслуги");

        assertTrue(response.text().contains("уже есть"));
        assertEquals(1, countServices(USER));
    }

    @Test
    void addWithoutNameIsRejected() {
        Response response = run("add");

        assertTrue(response.text().contains("Укажите название"));
        assertEquals(0, countServices(USER));
    }

    @Test
    void tooLongNameIsRejected() {
        String longName = "x".repeat(ServicesCommand.MAX_NAME_LENGTH + 1);

        Response response = run("add", longName);

        assertTrue(response.text().contains("слишком длинное"));
        assertEquals(0, countServices(USER));
    }

    @Test
    void nameOfMaximumLengthIsAccepted() {
        String name = "x".repeat(ServicesCommand.MAX_NAME_LENGTH);

        run("add", name);

        assertTrue(services.contains(USER, name));
    }

    // 3. remove

    @Test
    void removesService() {
        run("add", "Госуслуги");

        Response response = run("remove", "Госуслуги");

        assertFalse(services.contains(USER, "Госуслуги"));
        assertTrue(response.text().contains("удалён"));
    }

    @Test
    void removingMissingServiceIsReported() {
        Response response = run("remove", "Госуслуги");

        assertTrue(response.text().contains("нет в списке"));
    }

    @Test
    void removeWithoutNameIsRejected() {
        Response response = run("remove");

        assertTrue(response.text().contains("Укажите название"));
    }

    // 4. list

    @Test
    void emptyListIsReported() {
        Response response = run("list");

        assertTrue(response.text().contains("пуст"));
    }

    @Test
    void listShowsServicesInOrder() {
        run("add", "Госуслуги");
        run("add", "VK");

        String text = run("list").text();

        assertTrue(text.contains("1. Госуслуги"));
        assertTrue(text.contains("2. VK"));
    }

    @Test
    void usersSeeOnlyTheirOwnServices() {
        run(1L, "add", "Госуслуги");
        run(2L, "add", "VK");

        String text = run(1L, "list").text();

        assertTrue(text.contains("Госуслуги"));
        assertFalse(text.contains("VK"));
    }

    // 5. Разбор действия

    @Test
    void actionIsCaseInsensitive() {
        run("ADD", "Госуслуги");

        assertTrue(services.contains(USER, "Госуслуги"));
    }

    @Test
    void missingActionShowsUsage() {
        Response response = run();

        assertTrue(response.text().contains("Укажите действие"));
        assertTrue(response.text().contains(command.usage()));
    }

    @Test
    void unknownActionIsReported() {
        Response response = run("delete", "Госуслуги");

        assertTrue(response.text().contains("Неизвестное действие: delete"));
    }

    // 6. Сбой хранилища

    @Test
    void storageFailureIsReportedWithoutDetails() {
        services.failing = true;

        for (String action : List.of("list", "add", "remove")) {
            String text = run(action, "Госуслуги").text();

            assertTrue(text.contains("Попробуйте позже"), action);
            assertFalse(text.contains("Хранилище недоступно"), action);
        }
    }

    @Test
    void rejectsNullRepositories() {
        assertThrows(NullPointerException.class, () -> new ServicesCommand(null, services));
        assertThrows(NullPointerException.class, () -> new ServicesCommand(users, null));
    }

    private int countServices(long userId) {
        try {
            return services.findByOwner(userId).size();
        } catch (StorageException exception) {
            throw new IllegalStateException(exception);
        }
    }
}