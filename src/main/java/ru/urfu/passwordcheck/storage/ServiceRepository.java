package ru.urfu.passwordcheck.storage;

import java.util.List;

public interface ServiceRepository {
    List<TrackedService> findByOwner (long ownerId) throws StorageException;

    /** принимает long ownerId и String name, возвращает boolean: true, если добавлен, false, если такой у пользователя уже был **/
    boolean add (long ownerId, String name) throws StorageException;

    /** принимает те же параметры, возвращает boolean: true, если удалён, false, если такого не было. **/
    boolean remove(long ownerId, String name) throws StorageException;
}
