package ru.urfu.passwordcheck.command;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ru.urfu.passwordcheck.command.impl.CheckCommand;
import ru.urfu.passwordcheck.formatting.HtmlMessageHandler;
import ru.urfu.passwordcheck.formatting.HtmlResponseFormatter;
import ru.urfu.passwordcheck.leak.CachedRangeClient;
import ru.urfu.passwordcheck.leak.HibpPasswordLeakChecker;
import ru.urfu.passwordcheck.leak.LeakCheckException;
import ru.urfu.passwordcheck.leak.RangeClient;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class CheckIntegrationTest {

    private static final String PASSWORD = "password";

    private static final String PREFIX = "5BAA6";

    private static final String SUFFIX =
            "1E4C9B93F3F0682250B6CF8331B7EE68FD8";

    private AtomicInteger calls;
    private MessageHandler handler;

    @BeforeEach
    void setUp() {
        calls = new AtomicInteger();

        handler = createHandler(prefix -> {
            calls.incrementAndGet();

            assertEquals(PREFIX, prefix);

            return Map.of(SUFFIX, 125L);
        });
    }

    private MessageHandler createHandler(RangeClient rangeClient) {
        CommandRegistry registry = DefaultCommands.createRegistry();

        registry.register(
                new CheckCommand(
                        new HibpPasswordLeakChecker(
                                new CachedRangeClient(rangeClient, 128)
                        )
                )
        );

        return new HtmlMessageHandler(
                new CommandMessageHandler(registry),
                new HtmlResponseFormatter()
        );
    }

    @Test
    void checksLeakedPasswordThroughHandler() {
        String response = handler.handle(
                1L, "/check " + PASSWORD
        ).text();

        assertTrue(response.contains(
                "<b>Пароль обнаружен в базе утечек.</b>"
        ));

        assertTrue(response.contains(
                "Количество совпадений: <b>125</b>"
        ));

        assertEquals(1, calls.get());
    }

    @Test
    void reusesCachedRangeBetweenRequests() {
        String first = handler.handle(
                1L, "/check " + PASSWORD
        ).text();

        String second = handler.handle(
                1L, "/check " + PASSWORD
        ).text();

        assertEquals(first, second);
        assertEquals(1, calls.get());
    }

    @Test
    void reusesCacheBetweenUsers() {
        handler.handle(1L, "/check " + PASSWORD);
        handler.handle(2L, "/check " + PASSWORD);

        assertEquals(1, calls.get());
    }

    @Test
    void reportsPasswordNotFound() {
        MessageHandler emptyHandler = createHandler(
                prefix -> Map.of()
        );

        String response = emptyHandler.handle(
                1L, "/check " + PASSWORD
        ).text();

        assertTrue(response.contains(
                "<b>Пароль не обнаружен в известных утечках.</b>"
        ));

        assertTrue(response.contains(
                "<i>Это не гарантирует его безопасность.</i>"
        ));
    }

    @Test
    void handlesApiFailure() {
        MessageHandler failingHandler = createHandler(prefix -> {
            throw new LeakCheckException("API недоступен");
        });

        String response = failingHandler.handle(
                1L, "/check " + PASSWORD
        ).text();

        assertTrue(response.contains("<b>Ошибка</b>"));
        assertTrue(response.contains("Попробуйте позже"));
        assertFalse(response.contains(PASSWORD));
    }

    @Test
    void rejectsMissingPasswordWithoutApiRequest() {
        String response = handler.handle(
                1L, "/check"
        ).text();

        assertTrue(response.contains(
                "<code>/check &lt;пароль&gt;</code>"
        ));

        assertEquals(0, calls.get());
    }

    @Test
    void rejectsExtraArgumentsWithoutApiRequest() {
        String response = handler.handle(
                1L, "/check first second"
        ).text();

        assertTrue(response.contains("Укажите один"));
        assertEquals(0, calls.get());
    }

    @Test
    void includesCheckInHelp() {
        String response = handler.handle(
                1L, "/help"
        ).text();

        assertTrue(response.contains("/check"));
        assertEquals(0, calls.get());
    }

    @Test
    void providesCheckHelp() {
        String response = handler.handle(
                1L, "/help check"
        ).text();

        assertTrue(response.contains("Have I Been Pwned"));
        assertTrue(response.contains(
                "/check &lt;пароль&gt;"
        ));

        assertEquals(0, calls.get());
    }

    @Test
    void doesNotExposePasswordOrHash() {
        String response = handler.handle(
                1L, "/check " + PASSWORD
        ).text();

        assertFalse(response.contains(PASSWORD));
        assertFalse(response.contains(PREFIX));
        assertFalse(response.contains(SUFFIX));
    }
}