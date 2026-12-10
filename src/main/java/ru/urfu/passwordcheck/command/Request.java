package ru.urfu.passwordcheck.command;

import java.util.List;

/**
 * Запрос пользователя к команде.
 *
 * @param userId id пользователя в Telegram
 * @param name имя команды без слеша
 * @param args аргументы команды через пробел
 */
public record Request(long userId, String name, List<String> args) {
}
