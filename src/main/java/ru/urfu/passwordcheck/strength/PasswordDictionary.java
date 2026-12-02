package ru.urfu.passwordcheck.strength;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class PasswordDictionary {

    private final Set<String> dictionary;

    public PasswordDictionary(Set<String> words) {
        Set<String> normalized = new HashSet<>();

        for (String word : words) {
            normalized.add(word.toLowerCase(Locale.ROOT));
        }

        this.dictionary = Set.copyOf(normalized);
    }

    public boolean contains(String password) {
        return dictionary.contains(password.toLowerCase(Locale.ROOT));
    }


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

    public int size() {
        return dictionary.size();
    }
}