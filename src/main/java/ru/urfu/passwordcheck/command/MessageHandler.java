
package ru.urfu.passwordcheck.command;

/**
 * Обрабатывает сообщения пользователя.
 *
 * <p>Не зависит от Telegram, поэтому логику бота можно проверять без него.
 */
public interface MessageHandler {

    /**
     * Отвечает на сообщение.
     *
     * @param userId id пользователя в Telegram
     * @param text текст сообщения
     * @return ответ пользователю
     */
    Response handle(long userId, String text);

}
