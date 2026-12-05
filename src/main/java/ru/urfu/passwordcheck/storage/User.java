package ru.urfu.passwordcheck.storage;

import java.time.Instant;
import java.util.Objects;

public record User(long id, boolean notificationsEnabled, Instant registeredAt) {
    public User{
        Objects.requireNonNull(registeredAt, "Дата регистрации не должна быть null");
    }
}
