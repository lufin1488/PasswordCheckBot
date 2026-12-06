package ru.urfu.passwordcheck.storage;

import java.util.Optional;

public interface UserRepository{
    Optional<User> find (long id) throws StorageException;

    /** принимает long id, возвращает User. Если пользователь уже есть, он не дублируется, а возвращается существующий **/
    User register(long id) throws StorageException;


    void setNotifications (long id, boolean enabled) throws StorageException;
}
