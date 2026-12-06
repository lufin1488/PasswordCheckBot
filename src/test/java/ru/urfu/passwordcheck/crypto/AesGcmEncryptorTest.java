package ru.urfu.passwordcheck.crypto;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class AesGcmEncryptorTest {

    private final Encryptor encryptor = new AesGcmEncryptor(newKey());

    // 1. Шифрование и расшифровка возвращают исходный текст

    @ParameterizedTest
    @ValueSource(strings = {"", "VK", "Госуслуги", "Сбер 🏦", "a b\tc\nd"})
    void decryptReturnsOriginalText(String plaintext) throws CryptoException {
        String ciphertext = encryptor.encrypt(plaintext);

        assertEquals(plaintext, encryptor.decrypt(ciphertext));
    }

    @Test
    void decryptReturnsOriginalLongText() throws CryptoException {
        String plaintext = "Госуслуги".repeat(1_000);

        assertEquals(plaintext, encryptor.decrypt(encryptor.encrypt(plaintext)));
    }

    // 2. Свойства шифротекста

    @Test
    void ciphertextDoesNotContainPlaintext() throws CryptoException {
        String plaintext = "Госуслуги";

        String ciphertext = encryptor.encrypt(plaintext);

        assertNotEquals(plaintext, ciphertext);
        assertFalse(ciphertext.contains(plaintext));
    }

    @Test
    void sameTextGivesDifferentCiphertexts() throws CryptoException {
        String first = encryptor.encrypt("Госуслуги");
        String second = encryptor.encrypt("Госуслуги");

        assertNotEquals(first, second);
    }

    // 3. Ошибки при расшифровке

    @Test
    void anotherKeyCannotDecrypt() throws CryptoException {
        Encryptor another = new AesGcmEncryptor(newKey());
        String ciphertext = encryptor.encrypt("Госуслуги");

        assertThrows(CryptoException.class, () -> another.decrypt(ciphertext));
    }

    @Test
    void tamperedCiphertextIsRejected() throws CryptoException {
        byte[] data = Base64.getDecoder().decode(encryptor.encrypt("Госуслуги"));
        data[data.length / 2] ^= 1;
        String tampered = Base64.getEncoder().encodeToString(data);

        assertThrows(CryptoException.class, () -> encryptor.decrypt(tampered));
    }

    @Test
    void notBase64IsRejected() {
        assertThrows(CryptoException.class, () -> encryptor.decrypt("это не base64!"));
    }

    @Test
    void tooShortDataIsRejected() {
        String tooShort = Base64.getEncoder().encodeToString(new byte[27]);

        assertThrows(CryptoException.class, () -> encryptor.decrypt(tooShort));
    }

    // 4. Конструктор

    @ParameterizedTest
    @ValueSource(ints = {16, 31, 33})
    void rejectsKeyOfWrongLength(int length) {
        SecretKey key = new SecretKeySpec(new byte[length], "AES");

        assertThrows(IllegalArgumentException.class, () -> new AesGcmEncryptor(key));
    }

    private static SecretKey newKey() {
        try {
            KeyGenerator generator = KeyGenerator.getInstance("AES");
            generator.init(256);
            return generator.generateKey();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}