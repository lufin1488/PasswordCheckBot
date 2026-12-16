package ru.urfu.passwordcheck.leak;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class LeakCheckResultTest {

    @ParameterizedTest
    @CsvSource({
            "0, false",
            "1, true",
            "100000, true",
            "9223372036854775807, true"
    })
    void determinesLeakStatus(long count, boolean expected) {
        var result = new LeakCheckResult(count);

        assertEquals(expected, result.isLeaked());
    }

    @ParameterizedTest
    @ValueSource(longs = {-1L, Long.MIN_VALUE})
    void rejectsNegativeCount(long count) {
        assertThrows(
                IllegalArgumentException.class,
                () -> new LeakCheckResult(count)
        );
    }
}