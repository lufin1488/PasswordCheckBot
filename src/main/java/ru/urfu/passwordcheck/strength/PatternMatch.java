package ru.urfu.passwordcheck.strength;

public record PatternMatch(int start, int length) {
    public PatternMatch {
        if (start < 0) {
            throw new IllegalArgumentException("Некорректный start");
        }
        if (length <= 0) {
            throw new IllegalArgumentException("Некорректный length");
        }
    }
}
