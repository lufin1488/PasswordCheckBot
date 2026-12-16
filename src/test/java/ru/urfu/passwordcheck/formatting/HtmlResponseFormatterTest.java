package ru.urfu.passwordcheck.formatting;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HtmlResponseFormatterTest {

    private final HtmlResponseFormatter formatter =
            new HtmlResponseFormatter();

    @Test
    void formatsGeneratedPassword() {
        assertEquals(
                "<b>Сгенерированный пароль:</b>\n"
                        + "<code>Ab7&lt;&amp;&gt;</code>",
                formatter.format(
                        "/gen",
                        "Сгенерированный пароль:\nAb7<&>"
                )
        );
    }

    @Test
    void formatsStrengthScore() {
        assertEquals(
                "<b>Оценка стойкости пароля:</b>\n\n"
                        + "Баллы: <b>85/100</b>",
                formatter.format(
                        "/strength test123",
                        "Оценка стойкости пароля:\n\nБаллы: 85/100"
                )
        );
    }

    @Test
    void escapesServiceNames() {
        assertEquals(
                "<b>Ваши сервисы:</b>\n1. &lt;GitHub&gt; &amp; VK\n",
                formatter.format(
                        "/services list",
                        "Ваши сервисы:\n1. <GitHub> & VK\n"
                )
        );
    }

    @Test
    void formatsHelpCommand() {
        assertEquals(
                "<b>Доступные команды:</b>\n"
                        + "<code>/gen [длина]</code> — Генерация пароля",
                formatter.format(
                        "/help",
                        "Доступные команды:\n"
                                + "/gen [длина] — Генерация пароля"
                )
        );
    }

    @Test
    void formatsUsageInstructions() {
        assertEquals(
                "<b>Использование:</b> "
                        + "<code>/services add &lt;название&gt;</code>",
                formatter.format(
                        "/services",
                        "Использование: /services add <название>"
                )
        );
    }

    @Test
    void formatsErrorAndEscapesUserInput() {
        assertEquals(
                "<b>Ошибка:</b> Неизвестный аргумент: &lt;b&gt;",
                formatter.format(
                        "/gen <b>",
                        "Ошибка: Неизвестный аргумент: <b>"
                )
        );
    }

    @Test
    void formatsStorageError() {
        assertEquals(
                "<b>Ошибка</b>\n"
                        + "Не удалось обратиться к хранилищу. Попробуйте позже.",
                formatter.format(
                        "/services list",
                        "Не удалось обратиться к хранилищу. Попробуйте позже."
                )
        );
    }

    @Test
    void formatsExplanationAsItalic() {
        assertEquals(
                "<i>Время рассчитано для условных скоростей подбора.</i>",
                formatter.format(
                        "/strength test123",
                        "Время рассчитано для условных скоростей подбора."
                )
        );
    }

    @Test
    void formatsStartResponse() {
        String result = formatter.format(
                "/start",
                "Привет! Я PasswordCheck — бот для парольной гигиены.\n"
                        + "/services add <название>"
        );

        assertTrue(result.contains(
                "<b>Привет! Я PasswordCheck — бот для парольной гигиены.</b>"
        ));
        assertTrue(result.contains(
                "<code>/services add &lt;название&gt;</code>"
        ));
    }

    @Test
    void formatsAboutResponse() {
        assertEquals(
                "<b>PasswordCheck — бот для парольной гигиены.</b>\n"
                        + "<i>Ни один пароль не сохраняется.</i>",
                formatter.format(
                        "/about",
                        "PasswordCheck — бот для парольной гигиены.\n"
                                + "Ни один пароль не сохраняется."
                )
        );
    }

    @Test
    void preservesAuthorInformation() {
        String response = "Автор 1\nАвтор 2\n";

        assertEquals(response, formatter.format("/author", response));
    }

    @Test
    void safelyFormatsUnknownResponse() {
        assertEquals(
                "&lt;script&gt;&amp;",
                formatter.format("/unknown", "<script>&")
        );
    }

    @Test
    void handlesNullRequest() {
        assertEquals(
                "Обычный текст",
                formatter.format(null, "Обычный текст")
        );
    }

    @Test
    void preservesEmptyResponse() {
        assertEquals("", formatter.format("/help", ""));
    }

    @Test
    void preservesEmptyLines() {
        assertEquals(
                "Первая строка\n\nВторая строка\n",
                formatter.format(
                        "/about",
                        "Первая строка\n\nВторая строка\n"
                )
        );
    }
}