package ru.urfu.passwordcheck.crypto;

public interface Encryptor {
    String encrypt(String plaintext) throws CryptoException;
    String decrypt(String ciphertext) throws CryptoException;
}
