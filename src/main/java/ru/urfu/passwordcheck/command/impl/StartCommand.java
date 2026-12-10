package ru.urfu.passwordcheck.command.impl;

import ru.urfu.passwordcheck.command.Command;
import ru.urfu.passwordcheck.command.Request;
import ru.urfu.passwordcheck.command.Response;
import ru.urfu.passwordcheck.storage.StorageException;
import ru.urfu.passwordcheck.storage.UserRepository;

import java.util.Objects;

/**
 * Команда {@code /start}: регистрирует пользователя и здоровается.
 *
 * <p>Можно вызывать сколько угодно раз, данные не теряются.
 */
public final class StartCommand implements Command {

    private final UserRepository users;

    /**
     * Создаёт команду.
     *
     * @param users хранилище пользователей
     * @throws NullPointerException если хранилище {@code null}
     */
    public StartCommand(UserRepository users) {
        this.users = Objects.requireNonNull(users);
    }

    @Override
    public String name() {
        return "start";
    }

    @Override
    public String description() {
        return "Начало работы с ботом";
    }

    @Override
    public String usage() {
        return "/start";
    }

    @Override
    public String help() {
        return """
                Регистрирует вас в боте, чтобы он запоминал ваши сервисы.
                Повторный вызов безопасен: данные не теряются.
                """;
    }

    /**
     * Регистрирует пользователя и отвечает приветствием
     * с подсказкой, как добавить сервис.
     *
     * <p>Если упало хранилище, пишет «попробуйте позже», без подробностей.
     *
     * @param request запрос пользователя, аргументы не нужны
     * @return приветствие или сообщение об ошибке
     */
    @Override
    public Response execute(Request request) {
        try {
            users.register(request.userId());
        } catch (StorageException exception) {
            return new Response(
                    "Не удалось зарегистрироваться. Попробуйте позже."
            );
        }

        return new Response("""
                Привет! Я PasswordCheck — бот для парольной гигиены.

                Добавьте сервисы, которыми пользуетесь:
                /services add <название>

                Список всех команд: /help
                """);
    }
}
