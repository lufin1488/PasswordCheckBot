package ru.urfu.passwordcheck.strength;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;

class StrengthResultTest {

    @ParameterizedTest
    @ValueSource(doubles = {
            -1, Double.NaN, Double.POSITIVE_INFINITY
    })
    void rejectsInvalidEntropy(double entropy) {
        assertThrows(IllegalArgumentException.class,
                () -> new StrengthResult(entropy, 50, List.of()));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 101})
    void rejectsInvalidScore(int score) {
        assertThrows(IllegalArgumentException.class,
                () -> new StrengthResult(40, score, List.of()));
    }

    @ParameterizedTest
    @ValueSource(doubles = {
            0, -1, Double.NaN, Double.POSITIVE_INFINITY
    })
    void rejectsInvalidGuessSpeed(double speed) {
        var result = new StrengthResult(40, 50, List.of());

        assertThrows(IllegalArgumentException.class,
                () -> result.estimatedCrackSeconds(speed));
    }
}