package ru.urfu.passwordcheck;

import ru.urfu.passwordcheck.command.CommandMessageHandler;
import ru.urfu.passwordcheck.command.CommandRegistry;
import ru.urfu.passwordcheck.command.DefaultCommands;
import ru.urfu.passwordcheck.config.BotConfig;
import ru.urfu.passwordcheck.transport.EnhancedTelegramTransport;
import ru.urfu.passwordcheck.formatting.HtmlMessageHandler;
import ru.urfu.passwordcheck.formatting.HtmlResponseFormatter;

import ru.urfu.passwordcheck.crypto.AesGcmEncryptor;
import ru.urfu.passwordcheck.crypto.Encryptor;
import ru.urfu.passwordcheck.crypto.EnvKeyProvider;
import ru.urfu.passwordcheck.crypto.CryptoException;

import ru.urfu.passwordcheck.storage.Database;
import ru.urfu.passwordcheck.storage.UserRepository;
import ru.urfu.passwordcheck.storage.ServiceRepository;
import ru.urfu.passwordcheck.storage.SqliteUserRepository;
import ru.urfu.passwordcheck.storage.SqliteServiceRepository;
import ru.urfu.passwordcheck.storage.StorageException;

import ru.urfu.passwordcheck.leak.PasswordLeakChecker;
import ru.urfu.passwordcheck.leak.HibpPasswordLeakChecker;
import ru.urfu.passwordcheck.leak.HibpRangeClient;
import ru.urfu.passwordcheck.leak.CachedRangeClient;

import java.nio.file.Path;

/**
 * Точка входа. Собирает все части бота и запускает его.
 */
public class Main {

    private Main() {
    }

    /**
     * Запускает бота.
     *
     * <p>Нужны переменные окружения:
     * <ul>
     *     <li>{@code BOT_TOKEN} — токен бота;</li>
     *     <li>{@code DB_ENCRYPTION_KEY} — ключ шифрования базы;</li>
     *     <li>{@code DB_PATH} — путь к базе, необязательно,
     *         по умолчанию {@code data/passwordcheck.db}.</li>
     * </ul>
     *
     * <p>Если с базой или ключом что-то не так, бот не стартует
     * и пишет причину.
     *
     * @param args не используются
     */
    public static void main(String[] args) {
        BotConfig config = BotConfig.fromEnvironment();

        CommandRegistry registry;

        try {
            String databasePath = System.getenv("DB_PATH");

            if (databasePath == null || databasePath.isBlank()) {
                databasePath = "data/passwordcheck.db";
            }

            Encryptor encryptor = new AesGcmEncryptor(
                    new EnvKeyProvider().loadKey()
            );

            Database database = new Database(
                    Path.of(databasePath)
            );

            UserRepository users =
                    new SqliteUserRepository(database);

            ServiceRepository services =
                    new SqliteServiceRepository(
                            database, encryptor
                    );

            PasswordLeakChecker checker = new HibpPasswordLeakChecker(
                    new CachedRangeClient(
                            new HibpRangeClient(),
                            128
                    )
            );

            registry = DefaultCommands.createRegistry(
                    users, services, checker

            );

        } catch (StorageException | CryptoException exception) {
            System.err.println(
                    "Не удалось запустить хранилище: "
                            + exception.getMessage()
            );
            return;
        }

        EnhancedTelegramTransport transport =
                new EnhancedTelegramTransport(
                        config.token(),
                        new HtmlMessageHandler(
                                new CommandMessageHandler(registry),
                                new HtmlResponseFormatter()
                        )
                );

        transport.start();
        System.out.println("Бот запущен");
    }
}