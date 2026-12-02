package ru.urfu.passwordcheck.strength;

import java.util.List;

public record StrengthResult(
        double entropy,
        int score,
        List<String> reasons
) {
    public StrengthResult {
        if (!Double.isFinite(entropy) || entropy < 0) {
            throw new IllegalArgumentException(
                    "Некорректная энтропия"
            );
        }

        if (score < 0 || score > 100) {
            throw new IllegalArgumentException(
                    "Оценка должна быть от 0 до 100"
            );
        }

        reasons = List.copyOf(reasons);
    }

    public double estimatedCrackSeconds(double guessesPerSecond) {

        if (!Double.isFinite(guessesPerSecond) || guessesPerSecond <= 0) {
            throw new IllegalArgumentException("Некорректная скорость");
        }

        double combinations = Math.pow(2, entropy);
        double averageGuesses = (combinations + 1) / 2;

        return averageGuesses / guessesPerSecond;
    }


}