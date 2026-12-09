package ru.urfu.passwordcheck.crypto;

import javax.crypto.SecretKey;

/**
 * Откуда брать ключ шифрования.
 */
public interface KeyProvider {

    /**
     * Загружает ключ.
     *
     * @return ключ шифрования
     * @throws CryptoException если ключа нет или он неправильный
     */
    SecretKey loadKey() throws CryptoException;
}
