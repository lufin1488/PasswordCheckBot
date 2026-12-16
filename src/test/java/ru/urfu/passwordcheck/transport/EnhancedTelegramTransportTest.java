package ru.urfu.passwordcheck.transport;

import com.google.gson.Gson;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.BaseRequest;
import com.pengrad.telegrambot.response.BaseResponse;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import ru.urfu.passwordcheck.command.Response;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EnhancedTelegramTransportTest {

    private final Gson gson = new Gson();
    private final List<String> operations = new ArrayList<>();
    private final FakeTelegramBot bot = new FakeTelegramBot();

    private final EnhancedTelegramTransport transport =
            new EnhancedTelegramTransport(bot, (userId, text) -> {
                operations.add("handle");
                return new Response("<b>Ответ</b>");
            });

    @AfterEach
    void shutdown() {
        bot.shutdown();
    }

    @Test
    void sendsHtmlMessage() {
        transport.process(update("/help"));

        assertEquals(1, bot.requests.size());

        BaseRequest<?, ?> request = bot.requests.getFirst();

        assertEquals("sendMessage", request.getMethod());
        assertEquals(
                "HTML",
                String.valueOf(request.getParameters().get("parse_mode"))
        );
        assertEquals(
                "<b>Ответ</b>",
                request.getParameters().get("text")
        );
    }

    @Test
    void deletesStrengthMessage() {
        transport.process(update("/strength Test123"));

        assertEquals(2, bot.requests.size());
        assertEquals(
                "deleteMessage",
                bot.requests.getFirst().getMethod()
        );
    }

    @Test
    void deletesCheckMessage() {
        transport.process(update("/check Test123"));

        assertEquals(2, bot.requests.size());
        assertEquals(
                "deleteMessage",
                bot.requests.getFirst().getMethod()
        );
    }

    @Test
    void deletesCorrectMessage() {
        transport.process(update("/strength Test123"));

        BaseRequest<?, ?> request = bot.requests.getFirst();

        assertEquals(
                "100",
                String.valueOf(request.getParameters().get("chat_id"))
        );
        assertEquals(
                "42",
                String.valueOf(request.getParameters().get("message_id"))
        );
    }

    @Test
    void deletesBeforeHandling() {
        transport.process(update("/strength Test123"));

        assertEquals(
                List.of("deleteMessage", "handle", "sendMessage"),
                operations
        );
    }

    @Test
    void doesNotDeleteGenMessage() {
        transport.process(update("/gen 16"));

        assertEquals(
                List.of("handle", "sendMessage"),
                operations
        );
    }

    @Test
    void doesNotDeleteHelpMessage() {
        transport.process(update("/help"));

        assertEquals(
                List.of("handle", "sendMessage"),
                operations
        );
    }

    @Test
    void doesNotDeleteStrengthWithoutPassword() {
        transport.process(update("/strength"));

        assertEquals(
                List.of("handle", "sendMessage"),
                operations
        );
    }

    @Test
    void continuesWhenDeletionIsRejected() {
        bot.rejectDeletion = true;

        transport.process(update("/check Test123"));

        assertEquals(
                List.of("deleteMessage", "handle", "sendMessage"),
                operations
        );
    }

    @Test
    void continuesWhenDeletionThrowsException() {
        bot.failDeletion = true;

        assertDoesNotThrow(
                () -> transport.process(update("/strength Test123"))
        );

        assertEquals(
                List.of("deleteMessage", "handle", "sendMessage"),
                operations
        );
    }

    @Test
    void deletesMessageEvenWhenHandlerFails() {
        EnhancedTelegramTransport failingTransport =
                new EnhancedTelegramTransport(bot, (userId, text) -> {
                    operations.add("handle");
                    throw new IllegalStateException("Ошибка");
                });

        failingTransport.process(update("/check Test123"));

        assertEquals(
                List.of("deleteMessage", "handle", "sendMessage"),
                operations
        );

        assertTrue(
                String.valueOf(
                        bot.requests.getLast().getParameters().get("text")
                ).startsWith(EnhancedTelegramTransport.ERROR_TEXT)
        );
    }

    @Test
    void ignoresBlankMessage() {
        transport.process(update("   "));

        assertTrue(bot.requests.isEmpty());
        assertTrue(operations.isEmpty());
    }

    @Test
    void ignoresUpdateWithoutMessage() {
        transport.process(
                gson.fromJson("{\"update_id\":1}", Update.class)
        );

        assertTrue(bot.requests.isEmpty());
    }

    @Test
    void doesNotExposePasswordInErrorResponse() {
        EnhancedTelegramTransport failingTransport =
                new EnhancedTelegramTransport(bot, (userId, text) -> {
                    throw new IllegalStateException(text);
                });

        failingTransport.process(update("/strength Secret123"));

        String answer = String.valueOf(
                bot.requests.getLast().getParameters().get("text")
        );

        assertFalse(answer.contains("Secret123"));
    }

    @Test
    void warnsAboutTelegramInfrastructure() {
        transport.process(update("/strength Test123"));

        String answer = String.valueOf(
                bot.requests.getLast().getParameters().get("text")
        );

        assertTrue(answer.contains("Сообщение удалено"));
        assertTrue(answer.contains("не гарантирует"));
        assertTrue(answer.contains("Используйте только тестовые пароли"));
    }

    @Test
    void warnsWhenDeletionFails() {
        bot.rejectDeletion = true;

        transport.process(update("/check Test123"));

        String answer = String.valueOf(
                bot.requests.getLast().getParameters().get("text")
        );

        assertTrue(answer.contains("Не удалось удалить сообщение"));
    }

    @Test
    void doesNotWarnForRegularCommands() {
        transport.process(update("/help"));

        String answer = String.valueOf(
                bot.requests.getLast().getParameters().get("text")
        );

        assertFalse(answer.contains("Используйте только тестовые пароли"));
    }

    private Update update(String text) {
        String json = """
                {
                    "update_id": 1,
                    "message": {
                        "message_id": 42,
                        "from": {
                            "id": 100,
                            "is_bot": false,
                            "first_name": "Test"
                        },
                        "chat": {
                            "id": 100,
                            "type": "private"
                        },
                        "date": 1700000000,
                        "text": %s
                    }
                }
                """.formatted(gson.toJson(text));

        return gson.fromJson(json, Update.class);
    }

    private final class FakeTelegramBot extends TelegramBot {

        private final List<BaseRequest<?, ?>> requests =
                new ArrayList<>();

        private boolean rejectDeletion;
        private boolean failDeletion;

        FakeTelegramBot() {
            super("123456:TEST_TOKEN");
        }

        @Override
        public <
                T extends BaseRequest<T, R>,
                R extends BaseResponse
                > R execute(BaseRequest<T, R> request) {

            requests.add(request);
            operations.add(request.getMethod());

            if ("deleteMessage".equals(request.getMethod())) {
                if (failDeletion) {
                    throw new IllegalStateException("Ошибка удаления");
                }

                if (rejectDeletion) {
                    return gson.fromJson(
                            """
                            {
                                "ok": false,
                                "error_code": 403,
                                "description": "Forbidden"
                            }
                            """,
                            request.getResponseType()
                    );
                }
            }

            return gson.fromJson(
                    "{\"ok\":true}",
                    request.getResponseType()
            );
        }
    }
}