package ru.urfu.passwordcheck.leak;

/**
 * Проверяет наличие паролей в известных утечках.
 */
public interface PasswordLeakChecker {

    /**
     * Проверяет пароль на наличие в утечках.
     *
     * @param password проверяемый пароль
     * @return результат проверки
     * @throws LeakCheckException если проверку выполнить не удалось
     * @throws NullPointerException если пароль null
     * @throws IllegalArgumentException если пароль пустой
     */
    LeakCheckResult check(String password) throws LeakCheckException;
}
