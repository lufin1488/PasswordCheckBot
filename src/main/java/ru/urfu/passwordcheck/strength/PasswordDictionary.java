package ru.urfu.passwordcheck.strength;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Словарь самых частых паролей.
 *
 * <p>Слова хранятся в нижнем регистре, поэтому регистр при поиске не важен.
 */
public class PasswordDictionary {

    private final Set<String> dictionary;

    /**
     * Создаёт словарь из набора слов.
     *
     * @param words слова
     */
    public PasswordDictionary(Set<String> words) {
        Set<String> normalized = new HashSet<>();

        for (String word : words) {
            normalized.add(word.toLowerCase(Locale.ROOT));
        }

        this.dictionary = Set.copyOf(normalized);
    }

    /**
     * Есть ли пароль в словаре целиком.
     *
     * @param password пароль
     * @return {@code true}, если есть
     */
    public boolean contains(String password) {
        return dictionary.contains(password.toLowerCase(Locale.ROOT));
    }


    /**
     * Загружает словарь из ресурсов приложения. Одна непустая строка — одно слово.
     *
     * @param path путь к ресурсу, например {@code /dictionaries/common-passwords.txt}
     * @return словарь
     * @throws IllegalArgumentException если файла нет
     * @throws UncheckedIOException если файл не прочитался
     */
    public static PasswordDictionary fromResource(String path) {
        Set<String> words = new HashSet<>();

        try (InputStream stream =
                     PasswordDictionary.class.getResourceAsStream(path)) {

            if (stream == null) {
                throw new IllegalArgumentException(
                        "Словарь не найден: " + path
                );
            }

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(stream, StandardCharsets.UTF_8))) {

                String line;

                while ((line = reader.readLine()) != null) {
                    if (!line.isEmpty()) {
                        words.add(line);
                    }
                }
            }

        } catch (IOException e) {
            throw new UncheckedIOException("Ошибка чтения словаря", e);
        }

        return new PasswordDictionary(words);
    }

    /**
     * Ищет в пароле все слова из словаря, в том числе пересекающиеся.
     * Слова короче 4 символов пропускаются.
     *
     * @param password пароль
     * @return найденные куски
     */
    public List<PatternMatch> findMatches(String password) {
        String text = password.toLowerCase(Locale.ROOT);
        List<PatternMatch> matches = new ArrayList<>();
        for (String word : dictionary) {
            if (word.length() < 4) {
                continue;
            }

            int index = text.indexOf(word);

            while (index != -1) {
                PatternMatch newMatch = new PatternMatch(index, word.length());
                matches.add(newMatch);
                index = text.indexOf(word, index + 1);
            }
        }
        return matches;
    }

    /**
     * Сколько слов в словаре.
     *
     * @return размер словаря
     */
    public int size() {
        return dictionary.size();
    }
}
