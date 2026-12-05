package ru.urfu.passwordcheck.storage;

import java.time.Instant;
import java.util.Objects;

public record TrackedService(long ownerId, String name, Instant addedAt) {
    public TrackedService{
        Objects.requireNonNull(name, "Название сервиса не должно быть null");
        Objects.requireNonNull(addedAt, "AddedAt = null");

        if (name.isBlank()){
            throw new IllegalArgumentException("Имя пустое");
        }

    }
}
