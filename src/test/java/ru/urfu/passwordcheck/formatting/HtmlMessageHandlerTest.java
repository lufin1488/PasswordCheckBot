package ru.urfu.passwordcheck.formatting;

import org.junit.jupiter.api.Test;
import ru.urfu.passwordcheck.command.MessageHandler;
import ru.urfu.passwordcheck.command.Response;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class HtmlMessageHandlerTest {

    @Test
    void passesOriginalRequestToDelegate() {
        MessageHandler delegate = (userId, text) -> {
            assertEquals(42L, userId);
            assertEquals("/gen 16", text);

            return new Response("Ответ");
        };

        HtmlMessageHandler handler = new HtmlMessageHandler(
                delegate,
                new HtmlResponseFormatter()
        );

        assertEquals("Ответ", handler.handle(42, "/gen 16").text());
    }

    @Test
    void formatsDelegateResponse() {
        MessageHandler delegate = (userId, text) ->
                new Response("Сгенерированный пароль:\nAb7<&>");

        HtmlMessageHandler handler = new HtmlMessageHandler(
                delegate,
                new HtmlResponseFormatter()
        );

        assertEquals(
                "<b>Сгенерированный пароль:</b>\n"
                        + "<code>Ab7&lt;&amp;&gt;</code>",
                handler.handle(42, "/gen").text()
        );
    }

    @Test
    void callsDelegateOnlyOnce() {
        AtomicInteger calls = new AtomicInteger();

        MessageHandler delegate = (userId, text) -> {
            calls.incrementAndGet();
            return new Response("Ответ");
        };

        HtmlMessageHandler handler = new HtmlMessageHandler(
                delegate,
                new HtmlResponseFormatter()
        );

        handler.handle(42, "/services add GitHub");

        assertEquals(1, calls.get());
    }

    @Test
    void propagatesDelegateException() {
        MessageHandler delegate = (userId, text) -> {
            throw new IllegalStateException("Ошибка");
        };

        HtmlMessageHandler handler = new HtmlMessageHandler(
                delegate,
                new HtmlResponseFormatter()
        );

        assertThrows(
                IllegalStateException.class,
                () -> handler.handle(42, "/help")
        );
    }

    @Test
    void rejectsNullDelegate() {
        assertThrows(
                NullPointerException.class,
                () -> new HtmlMessageHandler(
                        null,
                        new HtmlResponseFormatter()
                )
        );
    }

    @Test
    void rejectsNullFormatter() {
        assertThrows(
                NullPointerException.class,
                () -> new HtmlMessageHandler(
                        (userId, text) -> new Response("Ответ"),
                        null
                )
        );
    }
}