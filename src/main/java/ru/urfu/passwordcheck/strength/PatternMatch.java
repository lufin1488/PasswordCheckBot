package ru.urfu.passwordcheck.strength;

/**
 * Найденный в пароле кусок: словарное слово, дата или повтор.
 *
 * @param start позиция, с которой начинается кусок
 * @param length длина куска
 */
public record PatternMatch(int start, int length) {

    /**
     * Проверяет границы.
     *
     * @throws IllegalArgumentException если позиция меньше нуля
     *                                  или длина не больше нуля
     */
    public PatternMatch {
        if (start < 0) {
            throw new IllegalArgumentException("Некорректный start");
        }
        if (length <= 0) {
            throw new IllegalArgumentException("Некорректный length");
        }
    }
}
