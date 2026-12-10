package ru.urfu.passwordcheck.command;

import java.util.*;

/**
 * Реестр команд бота.
 *
 * <p>Регистр в именах не важен. Команды отдаются в том порядке,
 * в каком их добавили.
 */
public class CommandRegistry {

    private final Map<String, Command> commands = new LinkedHashMap<>();

    /**
     * Создаёт пустой реестр.
     */
    public CommandRegistry() {
    }

    /**
     * Добавляет команду.
     *
     * @param command команда
     * @throws IllegalArgumentException если команда с таким именем уже есть
     */
    public void register(Command command) {
        String key = command.name().toLowerCase();
        if (commands.containsKey(key)) {
            throw new IllegalArgumentException("Команда уже зарегистрирована: " + key);
        }
        commands.put(key, command);
    }

    /**
     * Ищет команду по имени, регистр не важен.
     *
     * @param name имя команды без слеша
     * @return команда или пустой {@link Optional}, если такой нет
     */
    public Optional<Command> find(String name) {
        return Optional.ofNullable(commands.get(name.toLowerCase()));
    }

    /**
     * Все команды в порядке добавления.
     *
     * @return неизменяемая коллекция команд
     */
    public Collection<Command> all() {
        return List.copyOf(commands.values());
    }
}
