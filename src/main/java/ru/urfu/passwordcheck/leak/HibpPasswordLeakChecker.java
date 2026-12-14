
package ru.urfu.passwordcheck.leak;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.Objects;

/**
 * Проверяет наличие пароля в известных утечках
 * с использованием протокола k-anonymity.
 *
 * Вычисляет SHA-1 пароля и передаёт RangeClient
 * только первые пять символов хеша.
 * Сравнение суффиксов выполняется локально.
 */
public final class HibpPasswordLeakChecker implements PasswordLeakChecker {

    private static final int PREFIX_LENGTH = 5;

    private final RangeClient rangeClient;

    public HibpPasswordLeakChecker(RangeClient rangeClient) {
        this.rangeClient = Objects.requireNonNull(rangeClient);
    }

    @Override
    public LeakCheckResult check(String password)
            throws LeakCheckException {

        Objects.requireNonNull(password, "Пароль не может быть null");

        if (password.isEmpty()) {
            throw new IllegalArgumentException("Пароль не может быть пустым");
        }

        String hash = calculateSha1(password);

        String prefix = hash.substring(0, PREFIX_LENGTH);
        String suffix = hash.substring(PREFIX_LENGTH);

        Map<String, Long> range = rangeClient.fetchRange(prefix);

        long count = range.getOrDefault(suffix, 0L);

        return new LeakCheckResult(count);
    }

    private String calculateSha1(String password)
            throws LeakCheckException {

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");

            byte[] hash = digest.digest(
                    password.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of()
                    .withUpperCase()
                    .formatHex(hash);

        } catch (NoSuchAlgorithmException e) {
            throw new LeakCheckException(
                    "Алгоритм SHA-1 недоступен", e
            );
        }
    }
}
