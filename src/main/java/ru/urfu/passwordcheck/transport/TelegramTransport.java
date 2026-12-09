package ru.urfu.passwordcheck.transport;

import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.UpdatesListener;
import com.pengrad.telegrambot.model.Message;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import ru.urfu.passwordcheck.command.MessageHandler;

import java.util.Optional;

/**
 * Получает сообщения из Telegram и отправляет ответы.
 *
 * <p>Отвечает только на текст. Если при обработке что-то упало,
 * пользователь получает общее сообщение об ошибке.
 */
public class TelegramTransport {

    /**
     * Ответ, когда что-то пошло не так.
     */
    static final String ERROR_TEXT = "Что-то пошло не так. Попробуй ещё раз.";

    private final TelegramBot bot;
    private final MessageHandler handler;

    /**
     * Создаёт транспорт.
     *
     * @param token токен бота от BotFather
     * @param handler обработчик сообщений
     */
    public TelegramTransport(String token, MessageHandler handler) {
        this.bot = new TelegramBot(token);
        this.handler = handler;
    }

    /**
     * Начинает получать сообщения. Обработка идёт в фоне.
     */
    public void start() {
        bot.setUpdatesListener(updates -> {
            updates.forEach(this::process);
            return UpdatesListener.CONFIRMED_UPDATES_ALL;
        });
    }

    /**
     * Обрабатывает одно обновление и отвечает в тот же чат.
     *
     * @param update обновление от Telegram
     */
    private void process(Update update) {
        Message message = update.message();
        if (message == null || message.from() == null) {
            return;
        }
        replyTo(message.from().id(), message.text())
                .ifPresent(text -> bot.execute(new SendMessage(message.chat().id(), text)));
    }

    /**
     * Готовит текст ответа на сообщение.
     *
     * @param userId id пользователя в Telegram
     * @param text текст сообщения
     * @return текст ответа или пустой {@link Optional}, если отвечать не надо
     */
    Optional<String> replyTo(long userId, String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(handler.handle(userId, text).text());
        } catch (RuntimeException e) {
            return Optional.of(ERROR_TEXT);
        }
    }
}
