package ru.urfu.passwordcheck.strength;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PasswordDictionaryTest {

    private final PasswordDictionary dictionary =
            new PasswordDictionary(
                    Set.of("password", "admin")
            );

    @Test
    void containsExistingPassword() {
        assertTrue(dictionary.contains("password"));
        assertTrue(dictionary.contains("PASSWORD"));
    }

    @Test
    void doesNotContainUnknownPassword() {
        assertFalse(dictionary.contains("kR7!mQ9"));
    }

    @Test
    void findsPatternInsidePassword() {
        assertTrue(
                dictionary.findMatches("xpassword7")
                        .contains(new PatternMatch(1, 8))
        );
    }

    @Test
    void loadsRealDictionary() {
        PasswordDictionary realDictionary =
                PasswordDictionary.fromResource(
                        "/dictionaries/common-passwords.txt"
                );

        assertTrue(realDictionary.contains("password"));
        assertTrue(realDictionary.contains("qwerty"));
        assertTrue(realDictionary.contains("123456"));
    }

    @Test
    void rejectsMissingResource() {
        assertThrows(
                IllegalArgumentException.class,
                () -> PasswordDictionary.fromResource(
                        "/missing-dictionary.txt"
                )
        );
    }
}