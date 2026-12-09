package ru.urfu.passwordcheck.storage;

import java.time.Instant;
import java.util.Objects;

/**
 * Пользователь бота.
 *
 * @param id id пользователя в Telegram
 * @param notificationsEnabled включены ли уведомления
 * @param registeredAt когда зарегистрировался
 */
public record User(long id, boolean notificationsEnabled, Instant registeredAt) {

    /**
     * Проверяет данные.
     *
     * @throws NullPointerException если дата регистрации {@code null}
     */
    public User {
        Objects.requireNonNull(registeredAt, "Дата регистрации не должна быть null");
    }
}
