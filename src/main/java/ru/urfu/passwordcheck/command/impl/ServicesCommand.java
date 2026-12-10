package ru.urfu.passwordcheck.command.impl;

import ru.urfu.passwordcheck.command.Command;
import ru.urfu.passwordcheck.command.Request;
import ru.urfu.passwordcheck.command.Response;
import ru.urfu.passwordcheck.storage.ServiceRepository;
import ru.urfu.passwordcheck.storage.StorageException;
import ru.urfu.passwordcheck.storage.TrackedService;
import ru.urfu.passwordcheck.storage.UserRepository;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Команда {@code /services}: список сервисов пользователя.
 *
 * <p>Действия:
 * <ul>
 *     <li>{@code list} — показать список;</li>
 *     <li>{@code add <название>} — добавить сервис;</li>
 *     <li>{@code remove <название>} — удалить сервис.</li>
 * </ul>
 *
 * <p>Регистр в действии не важен. Название может быть из нескольких
 * слов, максимум {@value #MAX_NAME_LENGTH} символа.
 *
 * <p>При добавлении пользователь регистрируется сам,
 * так что {@code /start} перед этим не обязателен.
 */
public final class ServicesCommand implements Command {

    /**
     * Максимальная длина названия сервиса.
     */
    static final int MAX_NAME_LENGTH = 64;

    private static final String STORAGE_ERROR =
            "Не удалось обратиться к хранилищу. Попробуйте позже.";

    private final UserRepository users;
    private final ServiceRepository services;

    /**
     * Создаёт команду.
     *
     * @param users хранилище пользователей
     * @param services хранилище сервисов
     * @throws NullPointerException если любое из хранилищ {@code null}
     */
    public ServicesCommand(UserRepository users, ServiceRepository services) {
        this.users = Objects.requireNonNull(users);
        this.services = Objects.requireNonNull(services);
    }

    @Override
    public String name() {
        return "services";
    }

    @Override
    public String description() {
        return "Список отслеживаемых сервисов";
    }

    @Override
    public String usage() {
        return "/services list | add <название> | remove <название>";
    }

    @Override
    public String help() {
        return """
                Управление списком сервисов, где у вас есть аккаунты.
                Сохраняются только названия, пароли не нужны.

                /services list — показать список
                /services add <название> — добавить сервис
                /services remove <название> — удалить сервис

                Примеры:
                /services add Госуслуги
                /services add Яндекс Почта
                /services remove Госуслуги
                """;
    }

    /**
     * Выполняет действие из первого аргумента: list, add или remove.
     *
     * <p>Если действие не то или с названием проблема, отвечает подсказкой.
     * Если упало хранилище, пишет «попробуйте позже», без подробностей.
     *
     * @param request запрос: действие и название сервиса
     * @return ответ пользователю
     */
    @Override
    public Response execute(Request request) {
        List<String> args = request.args();

        if (args.isEmpty()) {
            return usageError("Укажите действие.");
        }

        String action = args.getFirst().toLowerCase(Locale.ROOT);
        String serviceName = String.join(" ", args.subList(1, args.size()));

        try {
            return switch (action) {
                case "list" -> list(request.userId());
                case "add" -> add(request.userId(), serviceName);
                case "remove" -> remove(request.userId(), serviceName);
                default -> usageError("Неизвестное действие: " + args.getFirst());
            };
        } catch (StorageException exception) {
            return new Response(STORAGE_ERROR);
        }
    }

    /**
     * Нумерованный список сервисов пользователя.
     *
     * @param userId id пользователя
     * @return список или сообщение, что он пустой
     * @throws StorageException если с хранилищем что-то не так
     */
    private Response list(long userId) throws StorageException {
        List<TrackedService> tracked = services.findByOwner(userId);

        if (tracked.isEmpty()) {
            return new Response(
                    "Список сервисов пуст.\nДобавить: /services add <название>"
            );
        }

        StringBuilder answer = new StringBuilder("Ваши сервисы:\n");
        for (int i = 0; i < tracked.size(); i++) {
            answer.append(i + 1)
                    .append(". ")
                    .append(tracked.get(i).name())
                    .append("\n");
        }
        return new Response(answer.toString());
    }

    /**
     * Регистрирует пользователя и добавляет ему сервис.
     *
     * @param userId id пользователя
     * @param serviceName название сервиса
     * @return «добавлен», «уже есть» или ошибка в названии
     * @throws StorageException если с хранилищем что-то не так
     */
    private Response add(long userId, String serviceName) throws StorageException {
        String error = validateName(serviceName);
        if (error != null) {
            return usageError(error);
        }

        users.register(userId);

        if (services.add(userId, serviceName)) {
            return new Response("Сервис «" + serviceName + "» добавлен.");
        }
        return new Response("Сервис «" + serviceName + "» уже есть в списке.");
    }

    /**
     * Удаляет сервис у пользователя.
     *
     * @param userId id пользователя
     * @param serviceName название сервиса
     * @return «удалён», «нет в списке» или ошибка в названии
     * @throws StorageException если с хранилищем что-то не так
     */
    private Response remove(long userId, String serviceName) throws StorageException {
        String error = validateName(serviceName);
        if (error != null) {
            return usageError(error);
        }

        if (services.remove(userId, serviceName)) {
            return new Response("Сервис «" + serviceName + "» удалён.");
        }
        return new Response("Сервиса «" + serviceName + "» нет в списке.");
    }

    /**
     * Проверяет название сервиса.
     *
     * @param serviceName название
     * @return текст ошибки или {@code null}, если всё нормально
     */
    private static String validateName(String serviceName) {
        if (serviceName.isBlank()) {
            return "Укажите название сервиса.";
        }
        if (serviceName.length() > MAX_NAME_LENGTH) {
            return "Название слишком длинное: максимум "
                    + MAX_NAME_LENGTH + " символа.";
        }
        return null;
    }

    /**
     * Ответ с ошибкой и подсказкой, как вызывать команду.
     *
     * @param message что пошло не так
     * @return ответ пользователю
     */
    private Response usageError(String message) {
        return new Response(
                message
                        + "\nИспользование: " + usage()
                        + "\nПодробнее: /help services"
        );
    }
}
