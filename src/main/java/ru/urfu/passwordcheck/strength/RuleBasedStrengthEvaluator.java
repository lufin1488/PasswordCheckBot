package ru.urfu.passwordcheck.strength;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Оценивает стойкость пароля по длине, составу символов и найденным
 * предсказуемым кускам: словарным словам с подстановками, датам и повторам.
 *
 * <p>Пароль на 80 бит и больше получает 100 баллов.
 */
public final class RuleBasedStrengthEvaluator
        implements StrengthEvaluator {

    private final DictionaryPatternAnalyzer dictionaryAnalyzer;
    private final PasswordPatternAnalyzer patternAnalyzer;

    /**
     * Создаёт оценщик.
     *
     * @param dictionary словарь частых паролей
     * @throws NullPointerException если словарь {@code null}
     */
    public RuleBasedStrengthEvaluator(
            PasswordDictionary dictionary
    ) {
        this.dictionaryAnalyzer =
                new DictionaryPatternAnalyzer(dictionary);

        this.patternAnalyzer =
                new PasswordPatternAnalyzer(dictionaryAnalyzer);
    }

    /**
     * Считает сложность пароля в битах, баллы и объяснения.
     *
     * @param password пароль
     * @return результат оценки
     * @throws NullPointerException если пароль {@code null}
     * @throws IllegalArgumentException если пароль пустой
     *                                  или в нём недопустимые символы
     */
    @Override
    public StrengthResult evaluate(String password) {

        Objects.requireNonNull(password, "Пароль не должен быть null");

        if (password.isEmpty()) {
            throw new IllegalArgumentException(
                    "Пароль должен содержать символы"
            );
        }

        List<String> reasons = new ArrayList<>();

        int length = password.length();

        int alphabetSize =
                PasswordEntropyCalculator.calculateAlphabetSize(password);

        double baseEntropy =
                PasswordEntropyCalculator.calculateBaseEntropy(password);

        // 1. Поиск шаблонов
        Map<PatternMatch, Double> dictionaryPenalties =
                dictionaryAnalyzer.findPenalties(password, alphabetSize);

        PasswordPatternAnalyzer.PatternPenalties patternPenalties =
                patternAnalyzer.findPenalties(password, alphabetSize);

        Map<PatternMatch, Double> repeatedPenalties =
                patternPenalties.repeatedPenalties();

        Map<PatternMatch, Double> datePenalties =
                patternPenalties.datePenalties();

        // 2. Объединение штрафов
        Map<PatternMatch, Double> allPenalties = new HashMap<>();

        for (Map.Entry<PatternMatch, Double> entry
                : dictionaryPenalties.entrySet()) {
            allPenalties.merge(
                    entry.getKey(), entry.getValue(), Math::max
            );
        }

        for (Map.Entry<PatternMatch, Double> entry
                : repeatedPenalties.entrySet()) {
            allPenalties.merge(
                    entry.getKey(), entry.getValue(), Math::max
            );
        }

        for (Map.Entry<PatternMatch, Double> entry
                : datePenalties.entrySet()) {
            allPenalties.merge(
                    entry.getKey(), entry.getValue(), Math::max
            );
        }

        // 3. Расчёт суммарного штрафа
        double patternPenalty =
                patternAnalyzer.calculateTotalPenalty(
                        allPenalties, length
                );

        // 4. Проверка повторения всего пароля
        double repeatedPasswordPenalty =
                patternAnalyzer.calculateRepeatedPasswordPenalty(
                        password, alphabetSize
                );

        double totalPenalty =
                Math.max(patternPenalty, repeatedPasswordPenalty);

        // 5. Итоговая оценочная сложность
        double finalEntropy =
                Math.max(0, baseEntropy - totalPenalty);

        // 6. Перевод в стобалльную шкалу
        int score = (int) Math.round(
                Math.min(100, finalEntropy / 80 * 100)
        );

        // 7. Формирование объяснений
        if (!dictionaryPenalties.isEmpty()) {
            reasons.add("Обнаружены словарные совпадения");
        }

        if (!repeatedPenalties.isEmpty()) {
            reasons.add("Обнаружены повторения одинаковых символов");
        }

        if (!datePenalties.isEmpty()) {
            reasons.add("Пароль содержит календарную дату");
        }

        if (repeatedPasswordPenalty > 0) {
            reasons.add("Пароль состоит из повторяющихся групп");
        }

        if (reasons.isEmpty()) {
            reasons.add("Предсказуемые шаблоны не обнаружены");
        }

        return new StrengthResult(finalEntropy, score, reasons);
    }
}
