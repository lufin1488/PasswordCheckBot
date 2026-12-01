package ru.urfu.passwordcheck.command;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StrengthIntegrationTest {

    private final CommandMessageHandler handler =
            new CommandMessageHandler(DefaultCommands.createRegistry());

    @Test
    void evaluatesWeakPassword() {
        Response response = handler.handle(
                1L, "/strength 123456"
        );

        assertTrue(response.text().contains("Слабый"));
        assertTrue(response.text().contains("Причины"));
    }

    @Test
    void evaluatesStrongPassword() {
        Response response = handler.handle(
                1L, "/strength K7#mQ2!vR9@xL4$p"
        );

        assertTrue(response.text().contains("Сильный"));
    }

    @Test
    void handlesMissingPassword() {
        Response response = handler.handle(
                1L, "/strength"
        );

        assertTrue(response.text().contains("/strength"));
        assertTrue(response.text().contains("Укажите"));
    }

    @Test
    void helpCommand() {
        Response response = handler.handle(
                1L, "/help strength"
        );

        assertTrue(response.text().contains("/strength"));
        assertTrue(response.text().contains("стойкости"));
    }

    @Test
    void responseDoesNotRevealPassword() {
        String password = "K7#mQ2!vR9@xL4$p";

        Response response = handler.handle(
                1L, "/strength " + password
        );

        assertFalse(response.text().contains(password));
    }
}