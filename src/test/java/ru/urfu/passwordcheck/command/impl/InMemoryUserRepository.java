package ru.urfu.passwordcheck.command.impl;

import ru.urfu.passwordcheck.storage.StorageException;
import ru.urfu.passwordcheck.storage.User;
import ru.urfu.passwordcheck.storage.UserRepository;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Заглушка хранилища пользователей для тестов команд. */
class InMemoryUserRepository implements UserRepository {

    private final Map<Long, User> users = new HashMap<>();
    boolean failing;

    @Override
    public Optional<User> find(long id) throws StorageException {
        checkFailure();
        return Optional.ofNullable(users.get(id));
    }

    @Override
    public User register(long id) throws StorageException {
        checkFailure();
        return users.computeIfAbsent(id, key -> new User(key, true, Instant.now()));
    }

    @Override
    public void setNotifications(long id, boolean enabled) throws StorageException {
        checkFailure();
        User user = users.get(id);
        if (user != null) {
            users.put(id, new User(id, enabled, user.registeredAt()));
        }
    }

    int size() {
        return users.size();
    }

    private void checkFailure() throws StorageException {
        if (failing) {
            throw new StorageException("Хранилище недоступно");
        }
    }
}