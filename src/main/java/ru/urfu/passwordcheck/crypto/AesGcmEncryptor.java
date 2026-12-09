package ru.urfu.passwordcheck.crypto;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Objects;

/**
 * Шифрует строки через AES-256 (режим GCM).
 *
 * <p>Каждый раз берётся новый случайный IV, поэтому одно и то же
 * слово шифруется по-разному. IV лежит в начале зашифрованной строки.
 *
 * <p>Если строку подменить или взять другой ключ, расшифровать не выйдет.
 */
public final class AesGcmEncryptor implements Encryptor {

    /**
     * Длина ключа в байтах.
     */
    static final int KEY_LENGTH_BYTES = 32;

    private static final int IV_LENGTH_BYTES = 12;
    private static final int TAG_LENGTH_BITS = 128;
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";

    private final SecretKey key;
    private final SecureRandom random = new SecureRandom();

    /**
     * Создаёт шифратор с ключом.
     *
     * @param key ключ AES на 32 байта
     * @throws NullPointerException если ключ {@code null}
     * @throws IllegalArgumentException если ключ не 32 байта
     */
    public AesGcmEncryptor(SecretKey key) {
        Objects.requireNonNull(key, "Ключ null");

        if (key.getEncoded().length != KEY_LENGTH_BYTES) {
            throw new IllegalArgumentException("Длина ключа != " + KEY_LENGTH_BYTES);
        }

        this.key = key;
    }

    /**
     * Шифрует строку.
     *
     * @param plaintext открытый текст, можно и пустую строку
     * @return зашифрованная строка в Base64
     * @throws NullPointerException если текст {@code null}
     * @throws CryptoException если зашифровать не получилось
     */
    @Override
    public String encrypt(String plaintext) throws CryptoException {
        Objects.requireNonNull(plaintext, "В качестве текста передано Null");
        byte[] iv = new byte[IV_LENGTH_BYTES];
        random.nextBytes(iv);

        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);

            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_LENGTH_BITS, iv));

            byte[] encrypted = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            byte[] result = new byte[IV_LENGTH_BYTES + encrypted.length];

            System.arraycopy(iv, 0, result, 0, IV_LENGTH_BYTES);
            System.arraycopy(encrypted, 0, result, IV_LENGTH_BYTES, encrypted.length);

            return Base64.getEncoder().encodeToString(result);
        } catch (GeneralSecurityException exception) {
            throw new CryptoException("Не удалось зашифровать данные", exception);
        }
    }

    /**
     * Расшифровывает строку, которую вернул {@link #encrypt(String)}.
     *
     * @param ciphertext зашифрованная строка
     * @return исходный текст
     * @throws NullPointerException если строка {@code null}
     * @throws CryptoException если это не Base64, строка слишком короткая,
     *                         её подменили или ключ не тот
     */
    @Override
    public String decrypt(String ciphertext) throws CryptoException {
        Objects.requireNonNull(ciphertext, "В качестве текста передано Null");
        byte[] data;
        try {
            data = Base64.getDecoder().decode(ciphertext);
        } catch (IllegalArgumentException exception) {
            throw new CryptoException("Некорректный зашифрованный текст", exception);
        }
        if (data.length < IV_LENGTH_BYTES + (TAG_LENGTH_BITS / 8)) {
            throw new CryptoException("Зашифрованные данные слишком короткие");
        }

        byte[] iv = new byte[IV_LENGTH_BYTES];
        System.arraycopy(data, 0, iv, 0, IV_LENGTH_BYTES);

        byte[] encrypted = new byte[data.length - IV_LENGTH_BYTES];
        System.arraycopy(data, IV_LENGTH_BYTES, encrypted, 0, data.length - IV_LENGTH_BYTES);

        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);

            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_LENGTH_BITS, iv));

            byte[] decrypted = cipher.doFinal(encrypted);
            String result = new String(decrypted, StandardCharsets.UTF_8);
            return result;
        } catch (GeneralSecurityException exception) {
            throw new CryptoException("Не удалось дешифровать данные", exception);
        }
    }
}
