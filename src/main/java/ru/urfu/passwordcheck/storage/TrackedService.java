package ru.urfu.passwordcheck.storage;

import java.time.Instant;
import java.util.Objects;

/**
 * Сервис, который отслеживает пользователь. Храним только название,
 * никаких паролей.
 *
 * @param ownerId id пользователя, который добавил сервис
 * @param name название сервиса
 * @param addedAt когда добавлен
 */
public record TrackedService(long ownerId, String name, Instant addedAt) {

    /**
     * Проверяет данные.
     *
     * @throws NullPointerException если название или дата {@code null}
     * @throws IllegalArgumentException если название пустое
     */
    public TrackedService {
        Objects.requireNonNull(name, "Название сервиса не должно быть null");
        Objects.requireNonNull(addedAt, "AddedAt = null");

        if (name.isBlank()) {
            throw new IllegalArgumentException("Имя пустое");
        }
    }
}
