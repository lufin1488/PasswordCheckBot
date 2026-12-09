package ru.urfu.passwordcheck.crypto;

/**
 * Ошибка шифрования, расшифровки или загрузки ключа.
 */
public class CryptoException extends Exception {

    /**
     * Создаёт исключение с описанием ошибки.
     *
     * @param message что пошло не так
     */
    public CryptoException(String message) {
        super(message);
    }

    /**
     * Создаёт исключение с описанием и исходной ошибкой.
     *
     * @param message что пошло не так
     * @param cause исходная ошибка
     */
    public CryptoException(String message, Throwable cause) {
        super(message, cause);
    }
}
