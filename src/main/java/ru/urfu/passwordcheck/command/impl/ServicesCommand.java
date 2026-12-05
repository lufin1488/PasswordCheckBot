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

public final class ServicesCommand implements Command {

    static final int MAX_NAME_LENGTH = 64;

    private static final String STORAGE_ERROR =
            "Не удалось обратиться к хранилищу. Попробуйте позже.";

    private final UserRepository users;
    private final ServiceRepository services;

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

    private Response usageError(String message) {
        return new Response(
                message
                        + "\nИспользование: " + usage()
                        + "\nПодробнее: /help services"
        );
    }
}