package ru.urfu.passwordcheck.transport;

import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.UpdatesListener;
import com.pengrad.telegrambot.model.Message;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.model.request.ParseMode;
import com.pengrad.telegrambot.request.DeleteMessage;
import com.pengrad.telegrambot.request.SendMessage;

import ru.urfu.passwordcheck.command.MessageHandler;
import ru.urfu.passwordcheck.formatting.HtmlFormatter;

import java.util.Objects;
import java.util.Optional;

/**
 * Telegram-транспорт с HTML-разметкой и удалением секретных сообщений.
 */
public final class EnhancedTelegramTransport {

    static final String ERROR_TEXT =
            HtmlFormatter.bold("Ошибка")
                    + "\nЧто-то пошло не так. Попробуй ещё раз.";

    private final TelegramBot bot;
    private final MessageHandler handler;

    /**
     * Создаёт расширенный транспорт.
     *
     * @param token токен бота
     * @param handler обработчик сообщений с HTML-форматированием
     */
    public EnhancedTelegramTransport(String token, MessageHandler handler) {
        this(new TelegramBot(token), handler);
    }

    EnhancedTelegramTransport(TelegramBot bot, MessageHandler handler) {
        this.bot = Objects.requireNonNull(bot);
        this.handler = Objects.requireNonNull(handler);
    }

    /**
     * Запускает получение обновлений Telegram.
     */
    public void start() {
        bot.setUpdatesListener(updates -> {
            updates.forEach(this::process);
            return UpdatesListener.CONFIRMED_UPDATES_ALL;
        });
    }

    void process(Update update) {
        Message message = update.message();

        if (message == null || message.from() == null
                || message.chat() == null) {
            return;
        }

        String text = message.text();

        if (text == null || text.isBlank()) {
            return;
        }

        long chatId = message.chat().id();

        boolean sensitive = SensitiveCommandPolicy.shouldDelete(text);
        boolean deleted = false;

        if (sensitive) {
            deleted = deleteSensitiveMessage(chatId, message.messageId());
        }

        Optional<String> reply = replyTo(message.from().id(), text);

        if (reply.isPresent()) {
            String answer = reply.get();

            if (sensitive) {
                answer += "\n\n" + securityWarning(deleted);
            }

            bot.execute(createMessage(chatId, answer));
        }
    }

    private boolean deleteSensitiveMessage(long chatId, int messageId) {
        try {
            return bot.execute(
                    new DeleteMessage(chatId, messageId)
            ).isOk();
        } catch (RuntimeException exception) {
            return false;
        }
    }

    private String securityWarning(boolean deleted) {
        String warning = deleted
                ? "Сообщение удалено, но это не гарантирует "
                + "удаление данных из инфраструктуры Telegram."
                : "Не удалось удалить сообщение с паролем.";

        return HtmlFormatter.italic(
                warning + "\nИспользуйте только тестовые пароли."
        );
    }

    SendMessage createMessage(long chatId, String text) {
        return new SendMessage(chatId, text)
                .parseMode(ParseMode.HTML);
    }

    Optional<String> replyTo(long userId, String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }

        try {
            return Optional.of(handler.handle(userId, text).text());
        } catch (RuntimeException exception) {
            return Optional.of(ERROR_TEXT);
        }
    }
}