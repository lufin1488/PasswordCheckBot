package ru.urfu.passwordcheck.strength;

/**
 * Оценщик стойкости паролей.
 */
public interface StrengthEvaluator {

    /**
     * Оценивает пароль.
     *
     * @param password пароль
     * @return оценка и объяснения
     * @throws NullPointerException если пароль {@code null}
     * @throws IllegalArgumentException если пароль пустой
     *                                  или в нём неподдерживаемые символы
     */
    StrengthResult evaluate(String password);
}
