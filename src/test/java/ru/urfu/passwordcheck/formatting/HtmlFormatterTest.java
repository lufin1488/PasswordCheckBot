package ru.urfu.passwordcheck.formatting;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HtmlFormatterTest {

    @Test
    void escapesSpecialCharacters() {
        assertEquals("&lt;&amp;&gt;", HtmlFormatter.escape("<&>"));
    }

    @Test
    void preservesPlainText() {
        assertEquals("Пароль123", HtmlFormatter.escape("Пароль123"));
    }

    @Test
    void handlesEmptyText() {
        assertEquals("", HtmlFormatter.escape(""));
    }

    @Test
    void formatsBoldText() {
        assertEquals("<b>Результат</b>", HtmlFormatter.bold("Результат"));
    }

    @Test
    void formatsItalicText() {
        assertEquals("<i>Предупреждение</i>",
                HtmlFormatter.italic("Предупреждение"));
    }

    @Test
    void formatsPasswordAsCode() {
        assertEquals("<code>Ab7&lt;&amp;&gt;</code>",
                HtmlFormatter.code("Ab7<&>"));
    }

    @Test
    void formatsMultilineText() {
        assertEquals("<pre>Первая\nВторая</pre>",
                HtmlFormatter.pre("Первая\nВторая"));
    }

    @Test
    void preventsHtmlInjection() {
        assertEquals("<b>&lt;b&gt;test&lt;/b&gt;</b>",
                HtmlFormatter.bold("<b>test</b>"));
    }

    @Test
    void escapesExistingEntities() {
        assertEquals("&amp;lt;", HtmlFormatter.escape("&lt;"));
    }
}