package ru.urfu.passwordcheck.formatting;

import java.util.Objects;

/**
 * Форматирует текст сообщений с использованием HTML.
 */
public final class HtmlFormatter {

    private HtmlFormatter() {
    }

    /**
     * Экранирует специальные символы HTML.
     *
     * @param text исходный текст
     * @return безопасный для HTML текст
     */
    public static String escape(String text) {
        return Objects.requireNonNull(text)
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }

    public static String bold(String text) {
        return "<b>" + escape(text) + "</b>";
    }

    public static String italic(String text) {
        return "<i>" + escape(text) + "</i>";
    }

    public static String code(String text) {
        return "<code>" + escape(text) + "</code>";
    }

    public static String pre(String text) {
        return "<pre>" + escape(text) + "</pre>";
    }
}