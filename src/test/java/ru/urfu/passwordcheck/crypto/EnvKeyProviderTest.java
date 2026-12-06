package ru.urfu.passwordcheck.crypto;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import javax.crypto.SecretKey;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class EnvKeyProviderTest {

    private static final String VARIABLE = "DB_ENCRYPTION_KEY";

    // 1. Корректный ключ

    @Test
    void loadsKeyFromVariable() throws CryptoException {
        byte[] bytes = sequentialBytes(32);

        SecretKey key = providerWith(Base64.getEncoder().encodeToString(bytes)).loadKey();

        assertArrayEquals(bytes, key.getEncoded());
        assertEquals("AES", key.getAlgorithm());
    }

    @Test
    void ignoresSpacesAroundValue() throws CryptoException {
        byte[] bytes = sequentialBytes(32);
        String value = "  " + Base64.getEncoder().encodeToString(bytes) + "\n";

        assertArrayEquals(bytes, providerWith(value).loadKey().getEncoded());
    }

    @Test
    void loadedKeyWorksWithEncryptor() throws CryptoException {
        String value = Base64.getEncoder().encodeToString(sequentialBytes(32));
        Encryptor encryptor = new AesGcmEncryptor(providerWith(value).loadKey());

        assertEquals("Госуслуги", encryptor.decrypt(encryptor.encrypt("Госуслуги")));
    }

    // 2. Переменная не задана

    @Test
    void failsWhenVariableIsMissing() {
        KeyProvider provider = providerWith(null);

        assertThrows(CryptoException.class, provider::loadKey);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void failsWhenVariableIsBlank(String value) {
        assertThrows(CryptoException.class, providerWith(value)::loadKey);
    }

    // 3. Некорректное значение

    @Test
    void failsWhenValueIsNotBase64() {
        assertThrows(CryptoException.class, providerWith("это не base64!")::loadKey);
    }

    @ParameterizedTest
    @ValueSource(ints = {16, 31, 33})
    void failsWhenKeyHasWrongLength(int length) {
        String value = Base64.getEncoder().encodeToString(sequentialBytes(length));

        assertThrows(CryptoException.class, providerWith(value)::loadKey);
    }

    @Test
    void errorMessageDoesNotContainKey() {
        String value = Base64.getEncoder().encodeToString(sequentialBytes(16));

        CryptoException exception =
                assertThrows(CryptoException.class, providerWith(value)::loadKey);

        assertFalse(exception.getMessage().contains(value));
    }

    // 4. Чтение именно нужной переменной

    @Test
    void readsOnlyItsOwnVariable() {
        String value = Base64.getEncoder().encodeToString(sequentialBytes(32));
        KeyProvider provider = new EnvKeyProvider(
                name -> name.equals("OTHER_VARIABLE") ? value : null);

        assertThrows(CryptoException.class, provider::loadKey);
    }

    private static KeyProvider providerWith(String value) {
        return new EnvKeyProvider(name -> VARIABLE.equals(name) ? value : null);
    }

    private static byte[] sequentialBytes(int length) {
        byte[] bytes = new byte[length];
        for (int i = 0; i < length; i++) {
            bytes[i] = (byte) i;
        }
        return bytes;
    }
}