package ru.urfu.passwordcheck.leak;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Кеширует диапазоны хешей на время работы приложения.
 */
public final class CachedRangeClient implements RangeClient {

    private final RangeClient delegate;
    private final int maxEntries;

    private final Map<String, Map<String, Long>> cache =
            new LinkedHashMap<>(16, 0.75f, true);

    /**
     * Создаёт кеширующий клиент.
     *
     * @param delegate исходный клиент
     * @param maxEntries максимальное число диапазонов
     */
    public CachedRangeClient(
            RangeClient delegate,
            int maxEntries) {

        this.delegate = Objects.requireNonNull(delegate);

        if (maxEntries <= 0) {
            throw new IllegalArgumentException(
                    "Размер кеша должен быть положительным"
            );
        }

        this.maxEntries = maxEntries;
    }

    @Override
    public synchronized Map<String, Long> fetchRange(String prefix)
            throws LeakCheckException {

        Objects.requireNonNull(prefix);

        Map<String, Long> cached = cache.get(prefix);

        if (cached != null) {
            return cached;
        }

        Map<String, Long> range =
                Map.copyOf(delegate.fetchRange(prefix));

        cache.put(prefix, range);

        if (cache.size() > maxEntries) {
            cache.remove(cache.keySet().iterator().next());
        }

        return range;
    }
}