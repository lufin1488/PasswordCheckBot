package ru.urfu.passwordcheck.crypto;

import javax.crypto.SecretKey;

public interface KeyProvider {
    SecretKey loadKey() throws CryptoException;
}
