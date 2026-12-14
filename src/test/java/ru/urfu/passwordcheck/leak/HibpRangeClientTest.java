package ru.urfu.passwordcheck.leak;

import com.github.tomakehurst.wiremock.junit5.WireMockTest;
import com.github.tomakehurst.wiremock.junit5.WireMockRuntimeInfo;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import java.util.stream.Stream;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.junit.jupiter.api.Assertions.*;

@WireMockTest
class HibpRangeClientTest {

    private static final String PREFIX = "5BAA6";
    private static final String PATH = "/range/" + PREFIX;

    private static final String SUFFIX =
            "1E4C9B93F3F0682250B6CF8331B7EE68FD8";

    private static final String OTHER_SUFFIX =
            "00000000000000000000000000000000000";

    private HibpRangeClient client;

    @BeforeEach
    void setUp(WireMockRuntimeInfo info) {
        client = new HibpRangeClient(
                HttpClient.newHttpClient(),
                info.getHttpBaseUrl() + "/range/",
                Duration.ofSeconds(5)
        );
    }

    // Взаимодействие с API

    @Test
    void sendsCorrectRequest() throws LeakCheckException {
        stubFor(get(urlEqualTo(PATH))
                .willReturn(ok(SUFFIX + ":100")));

        client.fetchRange(PREFIX);

        verify(1, getRequestedFor(urlEqualTo(PATH))
                .withHeader("Add-Padding", equalTo("true")));
    }

    @Test
    void parsesRangeResponse() throws LeakCheckException {
        String body = SUFFIX + ":3000000000\r\n"
                + OTHER_SUFFIX + ":0\r\n";

        stubFor(get(urlEqualTo(PATH))
                .willReturn(ok(body)));

        Map<String, Long> result = client.fetchRange(PREFIX);

        assertEquals(
                Map.of(
                        SUFFIX, 3_000_000_000L,
                        OTHER_SUFFIX, 0L
                ),
                result
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> result.clear()
        );
    }

    // Валидация данных

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            "1234",
            "123456",
            "ZZZZZ",
            "5baa6",
            " ABCD"
    })
    void rejectsInvalidPrefix(String prefix) {
        assertThrows(
                IllegalArgumentException.class,
                () -> client.fetchRange(prefix)
        );

        verify(0, anyRequestedFor(anyUrl()));
    }

    @ParameterizedTest
    @MethodSource("malformedResponses")
    void rejectsMalformedResponse(String body) {
        stubFor(get(urlEqualTo(PATH))
                .willReturn(ok(body)));

        assertThrows(
                LeakCheckException.class,
                () -> client.fetchRange(PREFIX)
        );
    }

    private static Stream<String> malformedResponses() {
        return Stream.of(
                "",
                "   ",
                "INVALID",
                "ABC:100",
                "G".repeat(35) + ":100",
                SUFFIX + ":abc",
                SUFFIX + ":-1",
                SUFFIX + ":",
                SUFFIX + ":100:200",
                SUFFIX + ":9223372036854775808",
                SUFFIX + ":100\n" + SUFFIX + ":200",
                SUFFIX + ":100\nINVALID"
        );
    }

    // Обработка ошибок

    @ParameterizedTest
    @ValueSource(ints = {400, 429, 500, 503})
    void handlesHttpErrors(int status) {
        stubFor(get(urlEqualTo(PATH))
                .willReturn(aResponse().withStatus(status)));

        LeakCheckException exception = assertThrows(
                LeakCheckException.class,
                () -> client.fetchRange(PREFIX)
        );

        assertTrue(
                exception.getMessage().contains(
                        String.valueOf(status)
                )
        );
    }

    @Test
    void handlesConnectionFailure() {
        stubFor(get(urlEqualTo(PATH))
                .willReturn(aResponse().withFault(
                        com.github.tomakehurst.wiremock.http.Fault
                                .EMPTY_RESPONSE
                )));

        LeakCheckException exception = assertThrows(
                LeakCheckException.class,
                () -> client.fetchRange(PREFIX)
        );

        assertInstanceOf(
                IOException.class,
                exception.getCause()
        );
    }

    @Test
    void handlesInterruption() {
        stubFor(get(urlEqualTo(PATH))
                .willReturn(ok(SUFFIX + ":100")));

        try {
            Thread.currentThread().interrupt();

            LeakCheckException exception = assertThrows(
                    LeakCheckException.class,
                    () -> client.fetchRange(PREFIX)
            );

            assertInstanceOf(
                    InterruptedException.class,
                    exception.getCause()
            );

            assertTrue(Thread.currentThread().isInterrupted());

        } finally {
            Thread.interrupted();
        }
    }
}