package ru.urfu.passwordcheck.leak;

/**
 * Результат проверки пароля на наличие в утечках.
 *
 * @param count количество обнаруженных совпадений
 */
public record LeakCheckResult(long count) {

    public LeakCheckResult {
        if (count < 0) {
            throw new IllegalArgumentException(
                    "Количество совпадений не может быть отрицательным"
            );
        }
    }

    /**
     * Обнаружен ли пароль в известных утечках.
     */
    public boolean isLeaked() {
        return count > 0;
    }
}
