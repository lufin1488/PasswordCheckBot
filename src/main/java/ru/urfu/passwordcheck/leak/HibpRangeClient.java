package ru.urfu.passwordcheck.leak;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * HTTP-клиент для взаимодействия с HIBP Pwned Passwords Range API.
 *
 * Получает диапазон суффиксов SHA-1 по заданному префиксу.
 * Проверяет корректность ответа и возвращает неизменяемое
 * отображение суффиксов на количество совпадений.
 *
 * Не выполняет кеширование и повторные запросы.
 */
public final class HibpRangeClient implements RangeClient {

    private static final String DEFAULT_BASE_URL =
            "https://api.pwnedpasswords.com/range/";

    private final HttpClient httpClient;
    private final String baseUrl;
    private final Duration timeout;

    /**
     * Создаёт клиент HIBP с заданными настройками.
     *
     * @param httpClient HTTP-клиент для отправки запросов
     * @param baseUrl базовый URL Range API, заканчивающийся символом /
     * @param timeout максимальное время выполнения запроса
     */
    public HibpRangeClient(
            HttpClient httpClient,
            String baseUrl,
            Duration timeout
    ) {
        this.httpClient = Objects.requireNonNull(httpClient);
        this.baseUrl = Objects.requireNonNull(baseUrl);
        this.timeout = Objects.requireNonNull(timeout);
    }

    /**
     * Создаёт клиент с официальным адресом HIBP API
     * и таймаутом запроса в пять секунд.
     */
    public HibpRangeClient() {
        this(
                HttpClient.newHttpClient(),
                DEFAULT_BASE_URL,
                Duration.ofSeconds(5)
        );
    }

    @Override
    public Map<String, Long> fetchRange(String prefix)
            throws LeakCheckException {

        validatePrefix(prefix);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + prefix))
                .header("Add-Padding", "true")
                .timeout(timeout)
                .GET()
                .build();

        HttpResponse<String> response = sendRequest(request);

        if (response.statusCode() != 200) {
            throw new LeakCheckException(
                    "HIBP вернул HTTP " + response.statusCode()
            );
        }

        return parseResponse(response.body());
    }

    private void validatePrefix(String prefix) {
        if (prefix == null || !prefix.matches("[0-9A-F]{5}")) {
            throw new IllegalArgumentException(
                    "Некорректный префикс SHA-1"
            );
        }
    }

    private HttpResponse<String> sendRequest(HttpRequest request)
            throws LeakCheckException {

        try {
            return httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );
        } catch (IOException e) {
            throw new LeakCheckException(
                    "Ошибка соединения с HIBP", e
            );
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

            throw new LeakCheckException(
                    "Запрос к HIBP прерван", e
            );
        }
    }

    private Map<String, Long> parseResponse(String body)
            throws LeakCheckException {

        if (body.isBlank()) {
            throw new LeakCheckException("Пустой ответ HIBP");
        }

        Map<String, Long> range = new HashMap<>();

        for (String line : body.lines().toList()) {
            String[] parts = line.split(":", -1);

            if (parts.length != 2
                    || !parts[0].matches("[0-9A-F]{35}")
                    || !parts[1].matches("[0-9]+")) {

                throw new LeakCheckException(
                        "Некорректный формат ответа HIBP"
                );
            }

            long count;

            try {
                count = Long.parseLong(parts[1]);
            } catch (NumberFormatException e) {
                throw new LeakCheckException(
                        "Некорректное количество совпадений"
                );
            }

            if (range.putIfAbsent(parts[0], count) != null) {
                throw new LeakCheckException(
                        "Повторяющийся суффикс в ответе HIBP"
                );
            }
        }

        return Map.copyOf(range);
    }
}