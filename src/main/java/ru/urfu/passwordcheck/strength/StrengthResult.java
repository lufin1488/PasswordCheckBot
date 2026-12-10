package ru.urfu.passwordcheck.strength;

import java.util.List;

/**
 * Результат оценки пароля.
 *
 * @param entropy сложность в битах с учётом найденных слабых мест
 * @param score баллы от 0 до 100
 * @param reasons объяснения для пользователя
 */
public record StrengthResult(
        double entropy,
        int score,
        List<String> reasons
) {
    /**
     * Проверяет результат и делает список объяснений неизменяемым.
     *
     * @throws IllegalArgumentException если сложность отрицательная или не число,
     *                                  либо баллы не от 0 до 100
     */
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

    /**
     * Сколько в среднем займёт подбор перебором.
     * Считаем, что в среднем перебирают половину вариантов.
     *
     * @param guessesPerSecond сколько попыток в секунду
     * @return время в секундах
     * @throws IllegalArgumentException если скорость не больше нуля или не число
     */
    public double estimatedCrackSeconds(double guessesPerSecond) {

        if (!Double.isFinite(guessesPerSecond) || guessesPerSecond <= 0) {
            throw new IllegalArgumentException("Некорректная скорость");
        }

        double combinations = Math.pow(2, entropy);
        double averageGuesses = (combinations + 1) / 2;

        return averageGuesses / guessesPerSecond;
    }


}
