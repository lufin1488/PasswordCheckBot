package ru.urfu.passwordcheck.strength;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordEntropyCalculatorTest {

    // Проверка размера алфавита

    @Test
    void calculatesAlphabetSizeForLowercaseLetters() {
        assertEquals(
                26,
                PasswordEntropyCalculator.calculateAlphabetSize("abc")
        );
    }

    @Test
    void calculatesAlphabetSizeForUppercaseLetters() {
        assertEquals(
                26,
                PasswordEntropyCalculator.calculateAlphabetSize("ABC")
        );
    }

    @Test
    void calculatesAlphabetSizeForDigits() {
        assertEquals(
                10,
                PasswordEntropyCalculator.calculateAlphabetSize("12345")
        );
    }

    @Test
    void calculatesAlphabetSizeForSpecialCharacters() {
        assertEquals(
                33,
                PasswordEntropyCalculator.calculateAlphabetSize("!@#")
        );
    }

    @Test
    void calculatesAlphabetSizeForMixedCategories() {
        assertEquals(
                95,
                PasswordEntropyCalculator.calculateAlphabetSize("aA1!")
        );
    }

    @Test
    void doesNotCountRepeatedCharactersAsNewCategories() {
        assertEquals(
                26,
                PasswordEntropyCalculator.calculateAlphabetSize("aaaa")
        );
    }

    @Test
    void countsSpaceAsSpecialCharacter() {
        assertEquals(
                33,
                PasswordEntropyCalculator.calculateAlphabetSize(" ")
        );
    }

    @Test
    void acceptsLastPrintableAsciiCharacter() {
        assertEquals(
                33,
                PasswordEntropyCalculator.calculateAlphabetSize("~")
        );
    }

    // Проверка расчёта энтропии

    @Test
    void calculatesEntropyForLowercasePassword() {
        double expected = 4 * (Math.log(26) / Math.log(2));

        assertEquals(
                expected,
                PasswordEntropyCalculator.calculateBaseEntropy("aaaa"),
                0.0001
        );
    }

    @Test
    void calculatesEntropyForDigitsPassword() {
        double expected = 4 * (Math.log(10) / Math.log(2));

        assertEquals(
                expected,
                PasswordEntropyCalculator.calculateBaseEntropy("1234"),
                0.0001
        );
    }

    @Test
    void calculatesEntropyForMixedPassword() {
        double expected = 4 * (Math.log(95) / Math.log(2));

        assertEquals(
                expected,
                PasswordEntropyCalculator.calculateBaseEntropy("aA1!"),
                0.0001
        );
    }

    // Проверка некорректных входных данных

    @Test
    void rejectsNullPassword() {
        assertThrows(
                NullPointerException.class,
                () -> PasswordEntropyCalculator.calculateAlphabetSize(null)
        );
    }

    @Test
    void rejectsEmptyPassword() {
        assertThrows(
                IllegalArgumentException.class,
                () -> PasswordEntropyCalculator.calculateAlphabetSize("")
        );
    }

    @Test
    void rejectsPasswordWithUnicodeCharacters() {
        assertThrows(
                IllegalArgumentException.class,
                () -> PasswordEntropyCalculator.calculateAlphabetSize("Привет")
        );
    }

    @Test
    void rejectsPasswordWithControlCharacters() {
        assertThrows(
                IllegalArgumentException.class,
                () -> PasswordEntropyCalculator.calculateAlphabetSize(
                        String.valueOf((char) 31)
                )
        );
    }

    @Test
    void rejectsPasswordWithDeleteCharacter() {
        assertThrows(
                IllegalArgumentException.class,
                () -> PasswordEntropyCalculator.calculateAlphabetSize(
                        String.valueOf((char) 127)
                )
        );
    }
}