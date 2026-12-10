
package ru.urfu.passwordcheck.generator;

/**
 * Параметры генерации пароля.
 *
 * @param length длина, от 8 до 128
 * @param letters нужны ли буквы
 * @param digits нужны ли цифры
 * @param symbols нужны ли спецсимволы
 */
public record GenerationOptions(
        int length,
        boolean letters,
        boolean digits,
        boolean symbols
) {

    /**
     * Проверяет параметры.
     *
     * @throws IllegalArgumentException если длина не от 8 до 128
     *                                  или не выбран ни один вид символов
     */
    public GenerationOptions {

        if (length < 8 || length > 128) {
            throw new IllegalArgumentException(
                    "Длина пароля должна быть от 8 до 128"
            );
        }

        if (!letters && !digits && !symbols) {
            throw new IllegalArgumentException(
                    "Выберите хотя бы один набор символов"
            );
        }
    }
}
