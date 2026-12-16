
package ru.urfu.passwordcheck.command;

import ru.urfu.passwordcheck.leak.PasswordLeakChecker;
import ru.urfu.passwordcheck.command.impl.*;
import ru.urfu.passwordcheck.generator.SecurePasswordGenerator;
import ru.urfu.passwordcheck.strength.PasswordDictionary;
import ru.urfu.passwordcheck.strength.RuleBasedStrengthEvaluator;
import ru.urfu.passwordcheck.storage.UserRepository;
import ru.urfu.passwordcheck.storage.ServiceRepository;

/**
 * Собирает реестр со всеми командами бота.
 */
public final class DefaultCommands {

    private DefaultCommands() {
    }

    /**
     * Реестр с командами, которым не нужна база:
     * {@code /about}, {@code /author}, {@code /gen}, {@code /strength}, {@code /help}.
     *
     * @return реестр команд
     */
    public static CommandRegistry createRegistry() {
        CommandRegistry registry = new CommandRegistry();

        registry.register(new AboutCommand());
        registry.register(new AuthorCommand());
        registry.register(new GenCommand(new SecurePasswordGenerator()));
        PasswordDictionary dictionary = PasswordDictionary.fromResource(
                "/dictionaries/common-passwords.txt"
        );

        registry.register(
                new StrengthCommand(
                        new RuleBasedStrengthEvaluator(dictionary)
                )
        );
        registry.register(new HelpCommand(registry));

        return registry;
    }

    /**
     * Реестр со всеми командами, включая {@code /start} и {@code /services}.
     *
     * @param users хранилище пользователей
     * @param services хранилище сервисов
     * @return реестр команд
     */
    public static CommandRegistry createRegistry(
            UserRepository users,
            ServiceRepository services) {

        CommandRegistry registry = createRegistry();

        registry.register(new StartCommand(users));
        registry.register(new ServicesCommand(users, services));

        return registry;
    }

    /**
     * Реестр команд с поддержкой проверки паролей по базе утечек.
     *
     * @param users хранилище пользователей
     * @param services хранилище сервисов
     * @param checker компонент проверки утечек
     * @return реестр команд
     */
    public static CommandRegistry createRegistry(
            UserRepository users,
            ServiceRepository services,
            PasswordLeakChecker checker) {

        CommandRegistry registry = createRegistry(users, services);

        registry.register(new CheckCommand(checker));

        return registry;
    }
}
