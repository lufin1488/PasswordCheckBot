package ru.urfu.passwordcheck.command.impl;

import ru.urfu.passwordcheck.storage.ServiceRepository;
import ru.urfu.passwordcheck.storage.StorageException;
import ru.urfu.passwordcheck.storage.TrackedService;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Заглушка хранилища сервисов для тестов команд. */
class InMemoryServiceRepository implements ServiceRepository {

    private final List<TrackedService> services = new ArrayList<>();
    boolean failing;

    @Override
    public List<TrackedService> findByOwner(long ownerId) throws StorageException {
        checkFailure();
        return services.stream()
                .filter(service -> service.ownerId() == ownerId)
                .toList();
    }

    @Override
    public boolean add(long ownerId, String name) throws StorageException {
        checkFailure();
        if (contains(ownerId, name)) {
            return false;
        }
        services.add(new TrackedService(ownerId, name, Instant.now()));
        return true;
    }

    @Override
    public boolean remove(long ownerId, String name) throws StorageException {
        checkFailure();
        return services.removeIf(
                service -> service.ownerId() == ownerId && service.name().equals(name));
    }

    boolean contains(long ownerId, String name) {
        return services.stream()
                .anyMatch(service -> service.ownerId() == ownerId && service.name().equals(name));
    }

    private void checkFailure() throws StorageException {
        if (failing) {
            throw new StorageException("Хранилище недоступно");
        }
    }
}