package ru.urfu.passwordcheck.leak;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class HibpPasswordLeakCheckerTest {

    private static final String PREFIX = "5BAA6";

    private static final String SUFFIX =
            "1E4C9B93F3F0682250B6CF8331B7EE68FD8";

    private static final String OTHER_SUFFIX =
            "00000000000000000000000000000000000";

    @Test
    void findsLeakedPassword() throws LeakCheckException {
        long expectedCount = 3_000_000_000L;

        RangeClient client = prefix -> Map.of(
                SUFFIX, expectedCount,
                OTHER_SUFFIX, 100L
        );

        var checker = new HibpPasswordLeakChecker(client);

        LeakCheckResult result = checker.check("password");

        assertEquals(expectedCount, result.count());
        assertTrue(result.isLeaked());
    }

    @ParameterizedTest
    @MethodSource("rangesWithoutMatch")
    void returnsZeroWhenNotLeaked(Map<String, Long> range)
            throws LeakCheckException {

        var checker = new HibpPasswordLeakChecker(
                prefix -> range
        );

        LeakCheckResult result = checker.check("password");

        assertEquals(0L, result.count());
        assertFalse(result.isLeaked());
    }

    private static Stream<Map<String, Long>> rangesWithoutMatch() {
        return Stream.of(
                Map.of(),
                Map.of(OTHER_SUFFIX, 100L),
                Map.of(SUFFIX, 0L)
        );
    }

    @ParameterizedTest
    @CsvSource({
            "'password', '5BAA61E4C9B93F3F0682250B6CF8331B7EE68FD8'",
            "'пароль', '5670B4358AE287FE8E74C2FF6F6293F905409077'",
            "'P@ss!#', '5E655A9C9DBD49BF5657D3CC40B14D85B53D41E0'",
            "' password ', 'E6EE5DBAB4167ECE69097D192D7EE8B3B5AA5292'",
            "'   ', '088FB1A4AB057F4FCF7D487006499060C7FE5773'"
    })
    void hashesPasswordCorrectly(String password, String expectedHash)
            throws LeakCheckException {

        RangeClient client = prefix -> {
            assertEquals(expectedHash.substring(0, 5), prefix);

            return Map.of(expectedHash.substring(5), 42L);
        };

        var checker = new HibpPasswordLeakChecker(client);

        assertEquals(42L, checker.check(password).count());
    }


    @ParameterizedTest
    @NullAndEmptySource
    void rejectsInvalidPassword(String password) {
        RangeClient client = prefix ->
                fail("RangeClient не должен вызываться");

        var checker = new HibpPasswordLeakChecker(client);

        if (password == null) {
            assertThrows(
                    NullPointerException.class,
                    () -> checker.check(password)
            );
        } else {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> checker.check(password)
            );
        }
    }

    @Test
    void propagatesClientException() {
        var expected = new LeakCheckException("API недоступен");

        RangeClient client = prefix -> {
            throw expected;
        };

        var checker = new HibpPasswordLeakChecker(client);

        LeakCheckException actual = assertThrows(
                LeakCheckException.class,
                () -> checker.check("password")
        );

        assertSame(expected, actual);
    }
}