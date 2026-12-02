package ru.urfu.passwordcheck.command.impl;

import org.junit.jupiter.api.Test;

import ru.urfu.passwordcheck.command.Request;
import ru.urfu.passwordcheck.strength.StrengthResult;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StrengthCommandTest {

    @Test
    void acceptsCorrectArguments() {
        StrengthCommand command = new StrengthCommand(
                password -> {
                    assertEquals("Ab7!", password);

                    return new StrengthResult(
                            40,
                            50,
                            List.of("Тестовая причина")
                    );
                }
        );

        String text = command.execute(
                new Request(1L, "strength", List.of("Ab7!"))
        ).text();

        assertTrue(text.contains("50/100"));
        assertTrue(text.contains("Тестовая причина"));
        assertTrue(text.contains("Приблизительное время подбора"));
    }

    @Test
    void rejectsMissingArguments() {
        StrengthCommand command = new StrengthCommand(
                password -> fail("Оценщик не должен вызываться")
        );

        String text = command.execute(
                new Request(1L, "strength", List.of())
        ).text();

        assertTrue(text.contains("Укажите"));
    }

    @Test
    void rejectsExtraArguments() {
        StrengthCommand command = new StrengthCommand(
                password -> fail("Оценщик не должен вызываться")
        );

        String text = command.execute(
                new Request(1L, "strength", List.of("abc", "def"))
        ).text();

        assertTrue(text.contains("Укажите"));
    }
}