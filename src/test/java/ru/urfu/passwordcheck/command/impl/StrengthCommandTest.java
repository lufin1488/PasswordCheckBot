package ru.urfu.passwordcheck.command.impl;

import org.junit.jupiter.api.Test;
import ru.urfu.passwordcheck.command.Request;
import ru.urfu.passwordcheck.strength.StrengthEvaluator;
import ru.urfu.passwordcheck.strength.StrengthLevel;
import ru.urfu.passwordcheck.strength.StrengthResult;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StrengthCommandTest {

    @Test
    void commandNameIsStrength() {
        StrengthCommand command = new StrengthCommand(
                password -> new StrengthResult(
                        StrengthLevel.WEAK, List.of()
                )
        );

        assertEquals("strength", command.name());
    }

    @Test
    void weakPasswordReturnsWeakLevel() {
        StrengthCommand command = new StrengthCommand(
                password -> new StrengthResult(
                        StrengthLevel.WEAK,
                        List.of("Пароль слишком короткий")
                )
        );

        String text = command.execute(
                new Request(1L, "strength", List.of("123"))
        ).text();

        assertTrue(text.contains("Слабый"));
        assertTrue(text.contains("Пароль слишком короткий"));
    }

    @Test
    void mediumPasswordReturnsMediumLevel() {
        StrengthCommand command = new StrengthCommand(
                password -> new StrengthResult(
                        StrengthLevel.MEDIUM, List.of()
                )
        );

        String text = command.execute(
                new Request(1L, "strength", List.of("Test1234"))
        ).text();

        assertTrue(text.contains("Средний"));
    }

    @Test
    void strongPasswordReturnsStrongLevel() {
        StrengthCommand command = new StrengthCommand(
                password -> new StrengthResult(
                        StrengthLevel.STRONG, List.of()
                )
        );

        String text = command.execute(
                new Request(1L, "strength", List.of("TestPassword!"))
        ).text();

        assertTrue(text.contains("Сильный"));
    }

    @Test
    void missingPasswordReturnsUsage() {
        StrengthCommand command = new StrengthCommand(
                password -> {
                    fail("Оценщик не должен вызываться");
                    return null;
                }
        );

        String text = command.execute(
                new Request(1L, "strength", List.of())
        ).text();

        assertTrue(text.contains("/strength"));
    }

    @Test
    void multipleArgumentsReturnUsage() {
        StrengthCommand command = new StrengthCommand(
                password -> {
                    fail("Оценщик не должен вызываться");
                    return null;
                }
        );

        String text = command.execute(
                new Request(1L, "strength", List.of("one", "two"))
        ).text();

        assertTrue(text.contains("/strength"));
    }

    @Test
    void passwordIsPassedToEvaluatorUnchanged() {
        String expected = "Test!123";

        StrengthEvaluator evaluator = password -> {
            assertEquals(expected, password);

            return new StrengthResult(
                    StrengthLevel.MEDIUM, List.of()
            );
        };

        StrengthCommand command = new StrengthCommand(evaluator);

        command.execute(
                new Request(1L, "strength", List.of(expected))
        );
    }

    @Test
    void responseDoesNotRevealPassword() {
        String password = "SecretTest!123";

        StrengthCommand command = new StrengthCommand(
                value -> new StrengthResult(
                        StrengthLevel.STRONG, List.of()
                )
        );

        String text = command.execute(
                new Request(1L, "strength", List.of(password))
        ).text();

        assertFalse(text.contains(password));
    }

    @Test
    void evaluatorExceptionReturnsSafeError() {
        StrengthCommand command = new StrengthCommand(
                password -> {
                    throw new IllegalArgumentException(password);
                }
        );

        String text = command.execute(
                new Request(1L, "strength", List.of("Secret123"))
        ).text();

        assertTrue(text.contains("Не удалось"));
        assertFalse(text.contains("Secret123"));
    }

    @Test
    void helpContainsSecurityWarning() {
        StrengthCommand command = new StrengthCommand(
                password -> new StrengthResult(
                        StrengthLevel.WEAK, List.of()
                )
        );

        assertTrue(command.help().contains("сквозного шифрования"));
    }
}