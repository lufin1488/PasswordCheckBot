package ru.urfu.passwordcheck.leak;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class CachedRangeClientTest {

    @Test
    void rejectsNullDelegate() {
        assertThrows(
                NullPointerException.class,
                () -> new CachedRangeClient(null, 10)
        );
    }

    @Test
    void rejectsZeroCapacity() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new CachedRangeClient(prefix -> Map.of(), 0)
        );
    }

    @Test
    void rejectsNegativeCapacity() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new CachedRangeClient(prefix -> Map.of(), -1)
        );
    }

    @Test
    void rejectsNullPrefix() {
        CachedRangeClient client = new CachedRangeClient(
                prefix -> fail("Клиент не должен вызываться"),
                10
        );

        assertThrows(
                NullPointerException.class,
                () -> client.fetchRange(null)
        );
    }

    @Test
    void cachesRepeatedRequests() throws LeakCheckException {
        AtomicInteger calls = new AtomicInteger();

        CachedRangeClient client = new CachedRangeClient(
                prefix -> {
                    calls.incrementAndGet();
                    return Map.of("A".repeat(35), 100L);
                },
                10
        );

        assertEquals(
                client.fetchRange("ABCDE"),
                client.fetchRange("ABCDE")
        );

        assertEquals(1, calls.get());
    }

    @Test
    void separatesDifferentPrefixes() throws LeakCheckException {
        AtomicInteger calls = new AtomicInteger();

        CachedRangeClient client = new CachedRangeClient(
                prefix -> Map.of(
                        "A".repeat(35),
                        (long) calls.incrementAndGet()
                ),
                10
        );

        assertNotEquals(
                client.fetchRange("ABCDE"),
                client.fetchRange("12345")
        );

        assertEquals(2, calls.get());
    }

    @Test
    void evictsLeastRecentlyUsedEntry() throws LeakCheckException {
        AtomicInteger calls = new AtomicInteger();

        CachedRangeClient client = new CachedRangeClient(
                prefix -> {
                    calls.incrementAndGet();
                    return Map.of();
                },
                2
        );

        client.fetchRange("AAAAA");
        client.fetchRange("BBBBB");
        client.fetchRange("AAAAA");
        client.fetchRange("CCCCC");

        assertEquals(3, calls.get());

        client.fetchRange("AAAAA");

        assertEquals(3, calls.get());

        client.fetchRange("BBBBB");

        assertEquals(4, calls.get());
    }

    @Test
    void doesNotCacheFailedRequests() throws LeakCheckException {
        AtomicInteger calls = new AtomicInteger();

        CachedRangeClient client = new CachedRangeClient(
                prefix -> {
                    if (calls.incrementAndGet() == 1) {
                        throw new LeakCheckException("API недоступен");
                    }

                    return Map.of("A".repeat(35), 50L);
                },
                10
        );

        assertThrows(
                LeakCheckException.class,
                () -> client.fetchRange("ABCDE")
        );

        assertEquals(
                Map.of("A".repeat(35), 50L),
                client.fetchRange("ABCDE")
        );

        client.fetchRange("ABCDE");

        assertEquals(2, calls.get());
    }

    @Test
    void returnsImmutableRange() throws LeakCheckException {
        CachedRangeClient client = new CachedRangeClient(
                prefix -> Map.of("A".repeat(35), 100L),
                10
        );

        Map<String, Long> range = client.fetchRange("ABCDE");

        assertThrows(
                UnsupportedOperationException.class,
                () -> range.put("B".repeat(35), 200L)
        );
    }

    @Test
    void protectsCacheFromDelegateChanges()
            throws LeakCheckException {

        Map<String, Long> original = new HashMap<>();
        original.put("A".repeat(35), 100L);

        CachedRangeClient client = new CachedRangeClient(
                prefix -> original,
                10
        );

        client.fetchRange("ABCDE");

        original.put("A".repeat(35), 999L);

        assertEquals(
                100L,
                client.fetchRange("ABCDE").get("A".repeat(35))
        );
    }

    @Test
    void cachesEmptyRanges() throws LeakCheckException {
        AtomicInteger calls = new AtomicInteger();

        CachedRangeClient client = new CachedRangeClient(
                prefix -> {
                    calls.incrementAndGet();
                    return Map.of();
                },
                10
        );

        assertTrue(client.fetchRange("ABCDE").isEmpty());
        assertTrue(client.fetchRange("ABCDE").isEmpty());

        assertEquals(1, calls.get());
    }
}