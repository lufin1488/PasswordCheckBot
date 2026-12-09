package ru.urfu.passwordcheck.strength;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DictionaryPatternAnalyzerTest {

    private final PasswordDictionary dictionary =
            new PasswordDictionary(
                    Set.of("password", "admin", "qwerty", "hello")
            );

    private final DictionaryPatternAnalyzer analyzer =
            new DictionaryPatternAnalyzer(dictionary);

    // Проверка словарных совпадений

    @Test
    void detectsDictionaryWord() {
        Map<PatternMatch, Double> penalties =
                analyzer.findPenalties("password", 26);

        PatternMatch match = new PatternMatch(0, 8);

        assertTrue(penalties.containsKey(match));
        assertEquals(1, penalties.size());
        assertTrue(penalties.get(match) > 0);
    }

    @Test
    void detectsDictionaryWordInsideLongerPassword() {
        Map<PatternMatch, Double> penalties =
                analyzer.findPenalties("xpassword7", 36);

        PatternMatch match = new PatternMatch(1, 8);

        assertTrue(penalties.containsKey(match));
        assertTrue(penalties.get(match) > 0);
    }

    @Test
    void detectsMultipleDictionaryWords() {
        Map<PatternMatch, Double> penalties =
                analyzer.findPenalties("passwordadmin", 26);

        assertEquals(2, penalties.size());

        assertTrue(penalties.containsKey(
                new PatternMatch(0, 8)
        ));

        assertTrue(penalties.containsKey(
                new PatternMatch(8, 5)
        ));
    }

    @Test
    void doesNotDetectUnknownWords() {
        Map<PatternMatch, Double> penalties =
                analyzer.findPenalties("xT7#mQ9!vL2@kR8p", 95);

        assertTrue(penalties.isEmpty());
    }

    // Проверка регистра

    @Test
    void accountsForUppercaseLetters() {
        Map<PatternMatch, Double> penalties =
                analyzer.findPenalties("Password", 52);

        PatternMatch match = new PatternMatch(0, 8);

        double expected =
                8 * log2(52) - log2(4) - log2(18);

        assertTrue(penalties.containsKey(match));

        assertEquals(
                expected,
                penalties.get(match),
                0.0001
        );
    }

    // Проверка leet-подстановок

    @Test
    void detectsLeetSubstitutions() {
        String password = "P@ssw0rd";

        int alphabetSize =
                PasswordEntropyCalculator.calculateAlphabetSize(password);

        Map<PatternMatch, Double> penalties =
                analyzer.findPenalties(password, alphabetSize);

        PatternMatch match = new PatternMatch(0, 8);

        // Для слова password учитывается 26 вариантов
        // leet-подстановок с количеством замен до двух.
        double expected =
                8 * log2(95)
                        - log2(4)
                        - log2(14)
                        - log2(26);

        assertTrue(penalties.containsKey(match));

        assertEquals(
                expected,
                penalties.get(match),
                0.0001
        );
    }

    // Проверка объединения совпадений

    @Test
    void detectsOneAsLetterL() {
        String password = "he11o";

        int alphabetSize =
                PasswordEntropyCalculator.calculateAlphabetSize(password);

        Map<PatternMatch, Double> penalties =
                analyzer.findPenalties(password, alphabetSize);

        PatternMatch match = new PatternMatch(0, 5);

        // Слово hello находится только в варианте, где 1 заменяется на l.
        // Две замены в слове hello дают 11 вариантов:
        // без замен — 1, одна замена — 4, две замены — 6.
        // Регистр: все буквы строчные — 2 варианта.
        double expected =
                5 * log2(36)
                        - log2(4)
                        - log2(2)
                        - log2(11);

        assertEquals(1, penalties.size());

        assertEquals(
                expected,
                penalties.get(match),
                0.0001
        );
    }

    @Test
    void keepsMaximumPenaltyForSameInterval() {
        PasswordDictionary customDictionary =
                new PasswordDictionary(
                        Set.of("m@x1", "maxi", "maxl")
                );

        DictionaryPatternAnalyzer customAnalyzer =
                new DictionaryPatternAnalyzer(customDictionary);

        String password = "m@x1";

        int alphabetSize =
                PasswordEntropyCalculator.calculateAlphabetSize(password);

        Map<PatternMatch, Double> penalties =
                customAnalyzer.findPenalties(password, alphabetSize);

        PatternMatch match = new PatternMatch(0, 4);

        // Обычный вариант m@x1 имеет меньшую энтропию
        // представления, чем варианты с заменами.
        // Поэтому для интервала сохраняется максимальный штраф.
        double expected =
                4 * log2(69) - log2(3) - log2(2);

        assertEquals(1, penalties.size());

        assertEquals(
                expected,
                penalties.get(match),
                0.0001
        );
    }

    // Проверка конструктора

    @Test
    void rejectsNullDictionary() {
        assertThrows(
                NullPointerException.class,
                () -> new DictionaryPatternAnalyzer(null)
        );
    }

    private static double log2(double value) {
        return Math.log(value) / Math.log(2);
    }
}