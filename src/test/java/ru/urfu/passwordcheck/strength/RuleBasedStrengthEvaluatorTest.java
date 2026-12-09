package ru.urfu.passwordcheck.strength;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RuleBasedStrengthEvaluatorTest {

    private final StrengthEvaluator evaluator =
            new RuleBasedStrengthEvaluator(
                    new PasswordDictionary(
                            Set.of("password", "admin", "qwerty", "iloveyou")
                    )
            );

    //допустимость входных данных

    @Test
    void rejectsNullPassword() {
        assertThrows(
                NullPointerException.class,
                () -> evaluator.evaluate(null)
        );
    }

    @Test
    void rejectsEmptyPassword() {
        assertThrows(
                IllegalArgumentException.class,
                () -> evaluator.evaluate("")
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {"Ab7!", " ", "~"})
    void acceptsValidPassword(String password) {
        assertDoesNotThrow(() -> evaluator.evaluate(password));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Привет", "abc\n", "\u001F", "\u007F"})
    void rejectsInvalidCharacters(String password) {
        assertThrows(
                IllegalArgumentException.class,
                () -> evaluator.evaluate(password)
        );
    }

    //ожидаемое поведение

    @Test
    void detectsDate() {
        StrengthResult result = evaluator.evaluate("01.05.2005");

        assertTrue(result.reasons().contains(
                "Пароль содержит календарную дату"
        ));

        assertEquals(18.16, result.entropy(), 0.01);
    }

    @Test
    void ignoresInvalidDate() {
        StrengthResult result = evaluator.evaluate("31.02.2005");

        assertFalse(result.reasons().contains(
                "Пароль содержит календарную дату"
        ));
    }

    @ParameterizedTest
    @ValueSource(strings = {"password", "Password", "P@ssw0rd", "qwerty"})
    void detectsDictionaryPatterns(String password) {
        StrengthResult result = evaluator.evaluate(password);

        assertTrue(result.reasons().contains(
                "Обнаружены словарные совпадения"
        ));

        assertTrue(result.score() < 50);
    }

    @Test
    void randomLikePasswordGetsMaximumScore() {
        StrengthResult result =
                evaluator.evaluate("xT7#mQ9!vL2@kR8p");

        assertEquals(100, result.score());

        assertEquals(
                16 * Math.log(95) / Math.log(2),
                result.entropy(),
                0.0001
        );

        assertTrue(result.reasons().contains(
                "Предсказуемые шаблоны не обнаружены"
        ));
    }

    @Test
    void detectsRepeatedGroups() {
        StrengthResult result =
                evaluator.evaluate("Ab7!Ab7!Ab7!Ab7!");

        assertTrue(result.reasons().contains(
                "Пароль состоит из повторяющихся групп"
        ));

        assertEquals(28.28, result.entropy(), 0.01);
    }

    @Test
    void detectsRepeatedCharacters() {
        StrengthResult result =
                evaluator.evaluate("Ab7777!kQ9");

        assertTrue(result.reasons().contains(
                "Обнаружены повторения одинаковых символов"
        ));

        assertTrue(result.score() < 100);
    }
    @Test
    void detectsCombinedPatterns() {
        StrengthResult result =
                evaluator.evaluate("password7777!01.05.2005");

        assertEquals(
                java.util.List.of(
                        "Обнаружены словарные совпадения",
                        "Обнаружены повторения одинаковых символов",
                        "Пароль содержит календарную дату"
                ),
                result.reasons()
        );
    }

    @Test
    void preservesRepeatedGroupEntropy() {
        StrengthResult result =
                evaluator.evaluate("Ab7!Ab7!");

        double expected = 4 * Math.log(95) / Math.log(2) + 1;

        assertEquals(expected, result.entropy(), 0.0001);

        assertEquals(
                (int) Math.round(expected / 80 * 100),
                result.score()
        );

        assertTrue(result.reasons().contains(
                "Пароль состоит из повторяющихся групп"
        ));
    }
}