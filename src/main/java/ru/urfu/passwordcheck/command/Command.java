package ru.urfu.passwordcheck.command;

/**
 * Команда бота. Пользователь вызывает её сообщением вида {@code /имя}.
 */
public interface Command {

    /**
     * Имя команды без слеша, например {@code help}.
     *
     * @return имя команды
     */
    String name();

    /**
     * Короткое описание для списка команд.
     *
     * @return описание
     */
    String description();

    /**
     * Как вызывать команду, например {@code /gen [длина]}.
     *
     * @return строка использования
     */
    String usage();

    /**
     * Подробная справка, её показывает {@code /help <команда>}.
     *
     * @return текст справки
     */
    String help();

    /**
     * Выполняет команду.
     *
     * <p>Если что-то не так с аргументами, команда отвечает подсказкой,
     * а не кидает исключение.
     *
     * @param request запрос пользователя
     * @return ответ пользователю
     */
    Response execute(Request request);
}
