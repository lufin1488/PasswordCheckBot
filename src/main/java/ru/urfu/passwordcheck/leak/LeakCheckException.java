package ru.urfu.passwordcheck.leak;

/**
 * Ошибка проверки пароля на наличие в утечках.
 */
public class LeakCheckException extends Exception {

    public LeakCheckException(String message) {
        super(message);
    }

    public LeakCheckException(String message, Throwable cause) {
        super(message, cause);
    }
}
