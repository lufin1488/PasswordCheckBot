package ru.urfu.passwordcheck.storage;

import java.util.Optional;

/**
 * Хранилище пользователей бота.
 */
public interface UserRepository {

    /**
     * Ищет пользователя по id.
     *
     * @param id id пользователя в Telegram
     * @return пользователь или пустой {@link Optional}, если его нет
     * @throws StorageException если с хранилищем что-то не так
     */
    Optional<User> find(long id) throws StorageException;

    /**
     * Регистрирует пользователя. Уведомления у нового пользователя включены.
     *
     * <p>Если он уже есть, ничего не меняется, просто возвращается он же.
     *
     * @param id id пользователя в Telegram
     * @return пользователь
     * @throws StorageException если с хранилищем что-то не так
     */
    User register(long id) throws StorageException;

    /**
     * Включает или выключает уведомления. Если пользователя нет,
     * ничего не происходит.
     *
     * @param id id пользователя в Telegram
     * @param enabled {@code true} — включить, {@code false} — выключить
     * @throws StorageException если с хранилищем что-то не так
     */
    void setNotifications(long id, boolean enabled) throws StorageException;
}
