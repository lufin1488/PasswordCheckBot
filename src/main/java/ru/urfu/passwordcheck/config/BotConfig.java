package ru.urfu.passwordcheck.config;

import java.util.function.UnaryOperator;

/**
 * Настройки бота. Токен берётся из переменной окружения {@code BOT_TOKEN}.
 */
public final class BotConfig {

    private static final String TOKEN_VARIABLE = "BOT_TOKEN";

    private final String token;

    private BotConfig(String token) {
        this.token = token;
    }

    /**
     * Читает настройки из переменных окружения.
     *
     * @return настройки бота
     * @throws IllegalStateException если {@code BOT_TOKEN} не задан
     */
    public static BotConfig fromEnvironment() {
        return from(System::getenv);
    }

    /**
     * Читает настройки из переданного источника. Нужно для тестов.
     *
     * @param env функция: имя переменной → значение или {@code null}
     * @return настройки бота
     * @throws IllegalStateException если {@code BOT_TOKEN} не задан
     */
    static BotConfig from(UnaryOperator<String> env) {
        String value = env.apply(TOKEN_VARIABLE);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Не задана переменная окружения " + TOKEN_VARIABLE + ". См. .env.example");
        }
        return new BotConfig(value.strip());
    }

    /**
     * Токен бота.
     *
     * @return токен без пробелов по краям
     */
    public String token() {
        return token;
    }

    /**
     * Строка без самого токена, чтобы он не попал в логи.
     *
     * @return строковое представление
     */
    @Override
    public String toString() {
        return "BotConfig[token=***]";
    }
}
