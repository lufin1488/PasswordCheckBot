package ru.urfu.passwordcheck.command.impl;

import org.junit.jupiter.api.Test;

import ru.urfu.passwordcheck.command.Request;
import ru.urfu.passwordcheck.leak.LeakCheckException;
import ru.urfu.passwordcheck.leak.LeakCheckResult;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CheckCommandTest {

    @Test
    void returnsCorrectName() {
        CheckCommand command = new CheckCommand(
                password -> new LeakCheckResult(0)
        );

        assertEquals("check", command.name());
    }

    @Test
    void returnsDescription() {
        CheckCommand command = new CheckCommand(
                password -> new LeakCheckResult(0)
        );

        assertEquals(
                "Проверка пароля по базе утечек",
                command.description()
        );
    }

    @Test
    void returnsUsage() {
        CheckCommand command = new CheckCommand(
                password -> new LeakCheckResult(0)
        );

        assertEquals("/check <пароль>", command.usage());
    }

    @Test
    void returnsHelp() {
        CheckCommand command = new CheckCommand(
                password -> new LeakCheckResult(0)
        );

        assertTrue(command.help().contains("Have I Been Pwned"));
        assertTrue(command.help().contains(command.usage()));
    }

    @Test
    void rejectsNullChecker() {
        assertThrows(
                NullPointerException.class,
                () -> new CheckCommand(null)
        );
    }

    @Test
    void detectsLeakedPassword() {
        CheckCommand command = new CheckCommand(password -> {
            assertEquals("Test123!", password);
            return new LeakCheckResult(125);
        });

        String text = command.execute(
                new Request(1L, "check", List.of("Test123!"))
        ).text();

        assertTrue(text.contains("Пароль обнаружен"));
        assertTrue(text.contains("125"));
        assertTrue(text.contains("сменить"));
        assertFalse(text.contains("Test123!"));
    }

    @Test
    void reportsPasswordNotFound() {
        CheckCommand command = new CheckCommand(
                password -> new LeakCheckResult(0)
        );

        String text = command.execute(
                new Request(1L, "check", List.of("Test123!"))
        ).text();

        assertTrue(text.contains("Пароль не обнаружен"));
        assertTrue(text.contains("не гарантирует"));
        assertFalse(text.contains("Test123!"));
    }

    @Test
    void supportsLargeLeakCount() {
        CheckCommand command = new CheckCommand(
                password -> new LeakCheckResult(5_000_000_000L)
        );

        String text = command.execute(
                new Request(1L, "check", List.of("Test123!"))
        ).text();

        assertTrue(text.contains("5000000000"));
    }

    @Test
    void rejectsMissingArguments() {
        CheckCommand command = new CheckCommand(
                password -> fail("Проверка не должна вызываться")
        );

        String text = command.execute(
                new Request(1L, "check", List.of())
        ).text();

        assertTrue(text.contains("Укажите"));
    }

    @Test
    void rejectsExtraArguments() {
        CheckCommand command = new CheckCommand(
                password -> fail("Проверка не должна вызываться")
        );

        String text = command.execute(
                new Request(1L, "check", List.of("abc", "def"))
        ).text();

        assertTrue(text.contains("Укажите"));
    }

    @Test
    void rejectsEmptyPassword() {
        CheckCommand command = new CheckCommand(
                password -> fail("Проверка не должна вызываться")
        );

        String text = command.execute(
                new Request(1L, "check", List.of(""))
        ).text();

        assertTrue(text.contains("Укажите"));
    }

    @Test
    void handlesInvalidPassword() {
        CheckCommand command = new CheckCommand(password -> {
            throw new IllegalArgumentException(password);
        });

        String text = command.execute(
                new Request(1L, "check", List.of("Test123!"))
        ).text();

        assertEquals("Некорректный пароль.", text);
        assertFalse(text.contains("Test123!"));
    }

    @Test
    void handlesLeakCheckException() {
        CheckCommand command = new CheckCommand(password -> {
            throw new LeakCheckException(password);
        });

        String text = command.execute(
                new Request(1L, "check", List.of("Test123!"))
        ).text();

        assertTrue(text.contains("Попробуйте позже"));
        assertFalse(text.contains("Test123!"));
    }

    @Test
    void handlesUnexpectedException() {
        CheckCommand command = new CheckCommand(password -> {
            throw new IllegalStateException(password);
        });

        String text = command.execute(
                new Request(1L, "check", List.of("Test123!"))
        ).text();

        assertTrue(text.contains("Не удалось"));
        assertFalse(text.contains("Test123!"));
    }
}