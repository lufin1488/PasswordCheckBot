package ru.urfu.passwordcheck.leak;

import java.util.Map;

/**
 * Получает диапазон хешей паролей из базы утечек.
 */
public interface RangeClient {

    /**
     * Получает суффиксы хешей по заданному префиксу.
     *
     * @param prefix первые пять символов SHA-1
     * @return соответствие суффиксов количеству совпадений
     * @throws LeakCheckException если запрос не удалось выполнить
     */
    Map<String, Long> fetchRange(String prefix)
            throws LeakCheckException;
}
