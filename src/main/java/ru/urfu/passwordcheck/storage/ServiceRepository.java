package ru.urfu.passwordcheck.storage;

import java.util.List;

/**
 * Хранилище сервисов, которые отслеживают пользователи.
 *
 * <p>У каждого пользователя свой список.
 * Названия сравниваются с учётом регистра.
 */
public interface ServiceRepository {

    /**
     * Сервисы пользователя в порядке добавления.
     *
     * @param ownerId id пользователя
     * @return список сервисов, пустой, если их нет
     * @throws StorageException если с хранилищем что-то не так
     */
    List<TrackedService> findByOwner(long ownerId) throws StorageException;

    /**
     * Добавляет сервис пользователю. Если такой уже есть, второй раз не добавляет.
     *
     * @param ownerId id зарегистрированного пользователя
     * @param name название сервиса
     * @return {@code true}, если добавили; {@code false}, если такой уже был
     * @throws NullPointerException если название {@code null}
     * @throws IllegalArgumentException если название пустое
     * @throws StorageException если с хранилищем что-то не так
     *                          или пользователь не зарегистрирован
     */
    boolean add(long ownerId, String name) throws StorageException;

    /**
     * Удаляет сервис у пользователя.
     *
     * @param ownerId id пользователя
     * @param name название сервиса
     * @return {@code true}, если удалили; {@code false}, если такого не было
     * @throws StorageException если с хранилищем что-то не так
     */
    boolean remove(long ownerId, String name) throws StorageException;
}
