package ru.urfu.passwordcheck.command;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StrengthIntegrationTest {

    private final CommandMessageHandler handler =
            new CommandMessageHandler(
                    DefaultCommands.createRegistry()
            );

    @Test
    void evaluatesCommonPassword() {
        Response response = handler.handle(
                1L, "/strength password"
        );

        assertTrue(response.text().contains("Баллы:"));

        assertTrue(response.text().contains(
                "Обнаружены словарные совпадения"
        ));

        assertTrue(response.text().contains(
                "Приблизительное время подбора"
        ));
    }

    @Test
    void evaluatesStrongPassword() {
        Response response = handler.handle(
                1L, "/strength xT7#mQ9!vL2@kR8p"
        );

        assertTrue(response.text().contains("100/100"));
    }

    @Test
    void handlesMissingPassword() {
        Response response = handler.handle(
                1L, "/strength"
        );

        assertTrue(response.text().contains("Укажите"));
    }

    @Test
    void handlesExtraArguments() {
        Response response = handler.handle(
                1L, "/strength abc def"
        );

        assertTrue(response.text().contains("Укажите"));
    }
}