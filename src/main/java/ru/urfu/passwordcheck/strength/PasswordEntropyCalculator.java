package ru.urfu.passwordcheck.strength;

import java.util.Objects;

/**
 * Вычисляет базовую энтропию пароля на основе его длины
 * и количества возможных символов.
 *
 * <p>При расчёте учитываются четыре категории символов:
 * строчные буквы, заглавные буквы, цифры и специальные символы.
 *
 * <p>Поддерживаются только печатные ASCII-символы
 * с кодами от 32 до 126 включительно.
 *
 * <p>Расчёт предполагает независимый и равномерный выбор
 * каждого символа пароля. Полученная энтропия является
 * теоретической оценкой и не учитывает предсказуемость
 * пользовательского выбора пароля.
 *
 * <p>Класс не хранит состояние и предоставляет статические методы
 * для выполнения расчётов.
 */
public final class PasswordEntropyCalculator {

    private static final int DIGITS_SIZE = 10;
    private static final int UPPERCASE_SIZE = 26;
    private static final int LOWERCASE_SIZE = 26;
    private static final int SYMBOLS_SIZE = 33;

    /**
     * Запрещает создание экземпляров служебного класса.
     */
    private PasswordEntropyCalculator() {
    }

    /**
     * Рассчитывает базовую энтропию пароля в битах.
     *
     * <p>Энтропия определяется как произведение длины пароля
     * на логарифм по основанию 2 от размера используемого алфавита.
     *
     * <p>Перед расчётом проверяется допустимость входного пароля
     * и определяется количество возможных символов.
     *
     * @param password пароль, для которого рассчитывается энтропия
     * @return базовая энтропия пароля в битах
     * @throws NullPointerException если пароль равен {@code null}
     * @throws IllegalArgumentException если пароль пустой
     *                                  или содержит неподдерживаемые символы
     */
    static double calculateBaseEntropy(String password) {
        int alphabetSize = calculateAlphabetSize(password);
        int length = password.length();

        return length * (Math.log(alphabetSize) / Math.log(2));
    }

    /**
     * Определяет размер алфавита, использованного в пароле.
     *
     * <p>Для каждой обнаруженной категории учитывается
     * полное количество возможных символов:
     *
     * <ul>
     *     <li>строчные буквы — 26;</li>
     *     <li>заглавные буквы — 26;</li>
     *     <li>цифры — 10;</li>
     *     <li>специальные символы и пробел — 33.</li>
     * </ul>
     *
     * <p>Если в пароле присутствуют символы нескольких категорий,
     * размеры соответствующих категорий суммируются.
     *
     * @param password пароль для определения используемых категорий
     * @return суммарное количество возможных символов алфавита
     * @throws NullPointerException если пароль равен {@code null}
     * @throws IllegalArgumentException если пароль пустой
     *                                  или содержит символы за пределами
     *                                  печатного ASCII-диапазона
     */
    static int calculateAlphabetSize(String password) {
        Objects.requireNonNull(
                password,
                "Пароль не должен быть null"
        );

        if (password.isEmpty()) {
            throw new IllegalArgumentException(
                    "Пароль должен содержать символы"
            );
        }

        boolean hasLowercase = false;
        boolean hasUppercase = false;
        boolean hasDigits = false;
        boolean hasSymbols = false;

        for (char c : password.toCharArray()) {
            if (c < 32 || c > 126) {
                throw new IllegalArgumentException(
                        "Некорректный символ"
                );
            }

            if (Character.isLowerCase(c)) {
                hasLowercase = true;
            }

            if (Character.isUpperCase(c)) {
                hasUppercase = true;
            }

            if (Character.isDigit(c)) {
                hasDigits = true;
            }

            if (!Character.isLetterOrDigit(c)) {
                hasSymbols = true;
            }
        }

        return (hasLowercase ? LOWERCASE_SIZE : 0)
                + (hasUppercase ? UPPERCASE_SIZE : 0)
                + (hasDigits ? DIGITS_SIZE : 0)
                + (hasSymbols ? SYMBOLS_SIZE : 0);
    }
}