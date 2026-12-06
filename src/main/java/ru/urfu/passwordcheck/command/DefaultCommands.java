
package ru.urfu.passwordcheck.command;

import ru.urfu.passwordcheck.command.impl.*;
import ru.urfu.passwordcheck.generator.SecurePasswordGenerator;
import ru.urfu.passwordcheck.strength.PasswordDictionary;
import ru.urfu.passwordcheck.strength.RuleBasedStrengthEvaluator;
import ru.urfu.passwordcheck.storage.UserRepository;
import ru.urfu.passwordcheck.storage.ServiceRepository;

public final class DefaultCommands {

    private DefaultCommands() {
    }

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
    public static CommandRegistry createRegistry(
            UserRepository users,
            ServiceRepository services) {

        CommandRegistry registry = createRegistry();

        registry.register(new StartCommand(users));
        registry.register(new ServicesCommand(users, services));

        return registry;
    }
}
