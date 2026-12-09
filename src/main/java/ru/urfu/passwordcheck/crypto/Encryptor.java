package ru.urfu.passwordcheck.crypto;

/**
 * Шифрует и расшифровывает строки.
 *
 * <p>То, что зашифровал {@link #encrypt(String)}, расшифровывается
 * {@link #decrypt(String)} с тем же ключом.
 */
public interface Encryptor {

    /**
     * Шифрует строку.
     *
     * @param plaintext открытый текст
     * @return зашифрованная строка
     * @throws NullPointerException если текст {@code null}
     * @throws CryptoException если зашифровать не получилось
     */
    String encrypt(String plaintext) throws CryptoException;

    /**
     * Расшифровывает строку.
     *
     * @param ciphertext зашифрованная строка
     * @return исходный текст
     * @throws NullPointerException если строка {@code null}
     * @throws CryptoException если строку подменили, она битая или ключ не тот
     */
    String decrypt(String ciphertext) throws CryptoException;
}
