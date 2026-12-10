
package ru.urfu.passwordcheck.generator;

/**
 * Генератор паролей.
 */
public interface PasswordGenerator {

    /**
     * Генерирует пароль.
     *
     * @param options длина и какие символы брать
     * @return новый пароль
     * @throws NullPointerException если параметры {@code null}
     */
    String generate(GenerationOptions options);

}
