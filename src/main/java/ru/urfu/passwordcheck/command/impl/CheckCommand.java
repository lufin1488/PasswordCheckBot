package ru.urfu.passwordcheck.command.impl;

import ru.urfu.passwordcheck.command.Command;
import ru.urfu.passwordcheck.command.Request;
import ru.urfu.passwordcheck.command.Response;
import ru.urfu.passwordcheck.leak.LeakCheckException;
import ru.urfu.passwordcheck.leak.LeakCheckResult;
import ru.urfu.passwordcheck.leak.PasswordLeakChecker;

import java.util.Objects;

/**
 * Команда проверки пароля на наличие в известных утечках.
 */
public final class CheckCommand implements Command {

    private final PasswordLeakChecker checker;

    /**
     * Создаёт команду проверки пароля.
     *
     * @param checker компонент проверки утечек
     */
    public CheckCommand(PasswordLeakChecker checker) {
        this.checker = Objects.requireNonNull(checker);
    }

    @Override
    public String name() {
        return "check";
    }

    @Override
    public String description() {
        return "Проверка пароля по базе утечек";
    }

    @Override
    public String usage() {
        return "/check <пароль>";
    }

    @Override
    public String help() {
        return """
                Проверка пароля по базе Have I Been Pwned.

                Использование:
                /check <пароль>

                В API передаётся только префикс хеша пароля.
                Используйте только тестовые пароли.
                """;
    }

    @Override
    public Response execute(Request request) {

        if (request.args().size() != 1
                || request.args().getFirst().isEmpty()) {
            return new Response(
                    "Укажите один тестовый пароль.\n" + usage()
            );
        }

        String password = request.args().getFirst();

        try {
            LeakCheckResult result = checker.check(password);

            if (result.isLeaked()) {
                return new Response(
                        "Проверка пароля:\n\n"
                                + "Пароль обнаружен в базе утечек.\n"
                                + "Количество совпадений: "
                                + result.count() + "\n\n"
                                + "Рекомендуется сменить этот пароль "
                                + "во всех сервисах, где он используется.\n\n"
                                + "Источник: Have I Been Pwned."
                );
            }

            return new Response(
                    "Проверка пароля:\n\n"
                            + "Пароль не обнаружен в известных утечках.\n\n"
                            + "Это не гарантирует его безопасность.\n\n"
                            + "Источник: Have I Been Pwned."
            );

        } catch (IllegalArgumentException e) {
            return new Response("Некорректный пароль.");
        } catch (LeakCheckException e) {
            return new Response(
                    "Не удалось проверить пароль. Попробуйте позже."
            );
        } catch (RuntimeException e) {
            return new Response(
                    "Не удалось выполнить проверку пароля."
            );
        }
    }
}