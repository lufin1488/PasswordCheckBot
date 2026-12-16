package ru.urfu.passwordcheck.formatting;

import ru.urfu.passwordcheck.command.MessageHandler;
import ru.urfu.passwordcheck.command.Response;

import java.util.Objects;

/**
 * Добавляет HTML-форматирование к ответам обработчика.
 */
public final class HtmlMessageHandler implements MessageHandler {

    private final MessageHandler delegate;
    private final HtmlResponseFormatter formatter;

    /**
     * Создаёт декоратор обработчика сообщений.
     *
     * @param delegate исходный обработчик
     * @param formatter форматировщик ответов
     */
    public HtmlMessageHandler(
            MessageHandler delegate,
            HtmlResponseFormatter formatter) {
        this.delegate = Objects.requireNonNull(delegate);
        this.formatter = Objects.requireNonNull(formatter);
    }

    @Override
    public Response handle(long userId, String text) {
        Response response = delegate.handle(userId, text);

        return new Response(
                formatter.format(text, response.text())
        );
    }
}