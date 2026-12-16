package ru.urfu.passwordcheck.formatting;

import java.util.Objects;
import java.util.StringJoiner;

/**
 * Преобразует текстовые ответы команд в безопасный HTML.
 */
public final class HtmlResponseFormatter {

    private static final String GENERATED_PASSWORD_HEADER =
            "Сгенерированный пароль:\n";

    /**
     * Форматирует ответ с учётом вызванной команды.
     *
     * @param request исходное сообщение пользователя
     * @param response текст ответа
     * @return отформатированный HTML
     */
    public String format(String request, String response) {
        Objects.requireNonNull(response);

        String command = commandName(request);

        if (command.equals("/gen")
                && response.startsWith(GENERATED_PASSWORD_HEADER)) {
            return formatGeneratedPassword(response);
        }

        StringJoiner result = new StringJoiner("\n");

        for (String line : response.split("\n", -1)) {
            result.add(formatLine(line, command));
        }

        return result.toString();
    }

    private String formatGeneratedPassword(String response) {
        String password = response.substring(
                GENERATED_PASSWORD_HEADER.length()
        );

        return HtmlFormatter.bold("Сгенерированный пароль:")
                + "\n"
                + HtmlFormatter.code(password);
    }

    private String formatLine(String line, String command) {

        if (line.isBlank()) {
            return HtmlFormatter.escape(line);
        }

        if (line.startsWith("Ошибка: ")) {
            return HtmlFormatter.bold("Ошибка:")
                    + " "
                    + HtmlFormatter.escape(line.substring(8));
        }

        if (isError(line)) {
            return HtmlFormatter.bold("Ошибка")
                    + "\n"
                    + HtmlFormatter.escape(line);
        }

        if (line.startsWith("Использование: ")) {
            return HtmlFormatter.bold("Использование:")
                    + " "
                    + HtmlFormatter.code(
                    line.substring("Использование: ".length())
            );
        }

        if (line.startsWith("Подробнее: ")) {
            return "Подробнее: "
                    + HtmlFormatter.code(
                    line.substring("Подробнее: ".length())
            );
        }

        if (line.startsWith("Список всех команд: ")) {
            return "Список всех команд: "
                    + HtmlFormatter.code(
                    line.substring("Список всех команд: ".length())
            );
        }

        if (line.startsWith("Добавить: ")) {
            return "Добавить: "
                    + HtmlFormatter.code(
                    line.substring("Добавить: ".length())
            );
        }

        if (line.startsWith("/")) {
            return formatCommandLine(line);
        }

        if (line.startsWith("Баллы: ")
                && command.equals("/strength")) {
            return "Баллы: "
                    + HtmlFormatter.bold(
                    line.substring("Баллы: ".length())
            );
        }

        if (line.startsWith("Количество совпадений: ")
                && command.equals("/check")) {
            return "Количество совпадений: "
                    + HtmlFormatter.bold(
                    line.substring("Количество совпадений: ".length())
            );
        }

        if (isHeading(line)) {
            return HtmlFormatter.bold(line);
        }

        if (isExplanation(line)) {
            return HtmlFormatter.italic(line);
        }

        return HtmlFormatter.escape(line);
    }

    private String formatCommandLine(String line) {
        int separator = line.indexOf(" — ");

        if (separator < 0) {
            return HtmlFormatter.code(line);
        }

        return HtmlFormatter.code(line.substring(0, separator))
                + " — "
                + HtmlFormatter.escape(line.substring(separator + 3));
    }

    private boolean isHeading(String line) {
        return switch (line) {
            case "Доступные команды:",
                 "Ваши сервисы:",
                 "Список сервисов пуст.",
                 "Оценка стойкости пароля:",
                 "Проверка пароля:",
                 "Пароль обнаружен в базе утечек.",
                 "Пароль не обнаружен в известных утечках.",
                 "Приблизительное время подбора:",
                 "Результаты анализа:",
                 "Примеры:",
                 "Добавьте сервисы, которыми пользуетесь:",
                 "Привет! Я PasswordCheck — бот для парольной гигиены.",
                 "PasswordCheck — бот для парольной гигиены." -> true;
            default -> false;
        };
    }

    private boolean isExplanation(String line) {
        return line.startsWith("Время рассчитано")
                || line.startsWith("Ни один пароль")
                || line.startsWith("Сохраняются только названия")
                || line.startsWith("Повторный вызов безопасен")
                || line.startsWith("Рекомендуется сменить этот пароль")
                || line.startsWith("Это не гарантирует его безопасность")
                || line.startsWith("Используйте только тестовые пароли");
    }

    private boolean isError(String line) {
        return line.startsWith("Не удалось")
                || line.startsWith("Некорректный пароль")
                || line.startsWith("Неизвестная команда")
                || line.startsWith("Неизвестное действие")
                || line.startsWith("Укажите ")
                || line.startsWith("Название слишком длинное")
                || line.startsWith("Команда должна начинаться")
                || line.startsWith("Введите команду");
    }

    private String commandName(String request) {
        if (request == null || request.isBlank()) {
            return "";
        }

        return request.strip().split("\\s+", 2)[0];
    }
}