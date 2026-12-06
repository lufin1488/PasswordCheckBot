package ru.urfu.passwordcheck.crypto;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;
import java.util.Objects;
import java.util.function.UnaryOperator;

public final class EnvKeyProvider implements KeyProvider {

    private static final String KEY_VARIABLE = "DB_ENCRYPTION_KEY";

    private final UnaryOperator<String> environment;

    public EnvKeyProvider() {
        this(System::getenv);
    }

    EnvKeyProvider(UnaryOperator<String> environment) {
        this.environment = Objects.requireNonNull(environment, "Окружение не должно быть null");
    }

    @Override
    public SecretKey loadKey() throws CryptoException {
        String value = environment.apply(KEY_VARIABLE);

        if (value == null || value.isBlank()) {
            throw new CryptoException("Не задана переменная окружения " + KEY_VARIABLE);
        }

        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(value.strip());
        } catch (IllegalArgumentException exception) {
            throw new CryptoException(
                    "Переменная " + KEY_VARIABLE + " должна содержать ключ в Base64", exception);
        }

        if (bytes.length != AesGcmEncryptor.KEY_LENGTH_BYTES) {
            throw new CryptoException("Ключ в переменной " + KEY_VARIABLE
                    + " должен быть длиной " + AesGcmEncryptor.KEY_LENGTH_BYTES + " байта");
        }

        return new SecretKeySpec(bytes, "AES");
    }
}
