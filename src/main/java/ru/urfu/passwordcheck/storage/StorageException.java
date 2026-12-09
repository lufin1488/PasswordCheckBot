package ru.urfu.passwordcheck.storage;

/**
 * Ошибка при чтении или записи в хранилище.
 */
public class StorageException extends Exception {

    /**
     * Создаёт исключение с описанием ошибки.
     *
     * @param message что пошло не так
     */
    public StorageException(String message) {
        super(message);
    }

    /**
     * Создаёт исключение с описанием и исходной ошибкой.
     *
     * @param message что пошло не так
     * @param cause исходная ошибка
     */
    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
