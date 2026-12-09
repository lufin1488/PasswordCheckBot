package ru.urfu.passwordcheck.strength;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Оценивает стойкость пароля на основе энтропии
 * и обнаруженных предсказуемых шаблонов.
 */
public final class RuleBasedStrengthEvaluator
        implements StrengthEvaluator {

    private final DictionaryPatternAnalyzer dictionaryAnalyzer;
    private final PasswordPatternAnalyzer patternAnalyzer;

    /**
     * Создаёт оценщик стойкости паролей.
     *
     * @param dictionary словарь распространённых паролей
     * @throws NullPointerException если словарь равен null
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
     * Вычисляет энтропию и итоговую оценку стойкости пароля.
     *
     * @param password оцениваемый пароль
     * @return результат оценки стойкости пароля
     * @throws NullPointerException если пароль равен null
     * @throws IllegalArgumentException если пароль пустой
     *         или содержит недопустимые символы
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