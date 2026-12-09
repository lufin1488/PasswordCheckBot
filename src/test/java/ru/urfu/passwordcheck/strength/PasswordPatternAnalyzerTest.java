package ru.urfu.passwordcheck.strength;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PasswordPatternAnalyzerTest {

    private final PasswordPatternAnalyzer analyzer =
            new PasswordPatternAnalyzer(
                    new DictionaryPatternAnalyzer(
                            new PasswordDictionary(
                                    Set.of("password", "admin", "qwerty")
                            )
                    )
            );

    @Test
    void detectsRepeatedCharacters() {
        var result = analyzer.findPenalties("Ab7777!kQ9", 95);

        assertEquals(1, result.repeatedPenalties().size());

        double expected = 3 * Math.log(95) / Math.log(2) - 2;

        assertEquals(
                expected,
                result.repeatedPenalties().get(new PatternMatch(2, 4)),
                0.0001
        );

        assertTrue(result.datePenalties().isEmpty());
    }

    @Test
    void ignoresShortRepetitions() {
        var result = analyzer.findPenalties("aaa", 26);

        assertTrue(result.repeatedPenalties().isEmpty());
    }

    @Test
    void detectsMultipleRepetitions() {
        var result = analyzer.findPenalties("aaaaBbbbb", 52);

        assertEquals(2, result.repeatedPenalties().size());

        assertTrue(result.repeatedPenalties()
                .containsKey(new PatternMatch(0, 4)));

        assertTrue(result.repeatedPenalties()
                .containsKey(new PatternMatch(5, 4)));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "01052005",
            "01.05.2005",
            "01/05/2005",
            "01-05-2005"
    })
    void detectsSupportedDateFormats(String password) {
        int alphabetSize =
                PasswordEntropyCalculator.calculateAlphabetSize(password);

        var result = analyzer.findPenalties(password, alphabetSize);

        assertEquals(1, result.datePenalties().size());

        assertTrue(result.datePenalties()
                .containsKey(new PatternMatch(0, password.length())));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "31.02.2005",
            "29.02.1900",
            "01.05-2005",
            "01.13.2005"
    })
    void ignoresInvalidDates(String password) {
        int alphabetSize =
                PasswordEntropyCalculator.calculateAlphabetSize(password);

        var result = analyzer.findPenalties(password, alphabetSize);

        assertTrue(result.datePenalties().isEmpty());
    }

    @Test
    void detectsLeapYearDate() {
        var result = analyzer.findPenalties("x29.02.2000y", 69);

        assertTrue(result.datePenalties()
                .containsKey(new PatternMatch(1, 10)));
    }

    @Test
    void returnsZeroWithoutPatterns() {
        assertEquals(
                0.0,
                analyzer.calculateTotalPenalty(Map.of(), 10),
                0.0001
        );
    }

    @Test
    void sumsNonOverlappingPenalties() {
        Map<PatternMatch, Double> penalties = Map.of(
                new PatternMatch(0, 4), 10.0,
                new PatternMatch(4, 4), 15.0
        );

        assertEquals(
                25.0,
                analyzer.calculateTotalPenalty(penalties, 8),
                0.0001
        );
    }

    @Test
    void selectsMaximumNonOverlappingPenalty() {
        Map<PatternMatch, Double> penalties = Map.of(
                new PatternMatch(0, 8), 20.0,
                new PatternMatch(4, 6), 15.0,
                new PatternMatch(8, 4), 8.0
        );

        assertEquals(
                28.0,
                analyzer.calculateTotalPenalty(penalties, 12),
                0.0001
        );
    }

    @Test
    void detectsRepeatedPasswordGroups() {
        double expected = 4 * Math.log(95) / Math.log(2) - 1;

        assertEquals(
                expected,
                analyzer.calculateRepeatedPasswordPenalty(
                        "Ab7!Ab7!", 95
                ),
                0.0001
        );
    }

    @Test
    void ignoresNonRepeatedPassword() {
        assertEquals(
                0.0,
                analyzer.calculateRepeatedPasswordPenalty(
                        "Ab7!Cd8?", 95
                ),
                0.0001
        );
    }

    @Test
    void repeatedGroupsAreCaseSensitive() {
        assertEquals(
                0.0,
                analyzer.calculateRepeatedPasswordPenalty("Abab", 52),
                0.0001
        );
    }

    @Test
    void considersDictionaryInsideRepeatedGroups() {
        PasswordPatternAnalyzer anotherAnalyzer =
                new PasswordPatternAnalyzer(
                        new DictionaryPatternAnalyzer(
                                new PasswordDictionary(
                                        Set.of("unrelated")
                                )
                        )
                );

        double dictionaryPenalty =
                analyzer.calculateRepeatedPasswordPenalty(
                        "passwordpassword", 26
                );

        double regularPenalty =
                anotherAnalyzer.calculateRepeatedPasswordPenalty(
                        "passwordpassword", 26
                );

        assertTrue(dictionaryPenalty > regularPenalty);
    }
}