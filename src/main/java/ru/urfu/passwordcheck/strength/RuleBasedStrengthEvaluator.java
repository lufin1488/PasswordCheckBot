
package ru.urfu.passwordcheck.strength;

import java.math.BigInteger;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class RuleBasedStrengthEvaluator
        implements StrengthEvaluator {

    private final DictionaryPatternAnalyzer dictionaryAnalyzer;




    private static final Pattern DATE_PATTERN = Pattern.compile(
            "(?<![0-9])([0-9]{2})([./-]?)([0-9]{2})\\2((?:19|20)[0-9]{2})(?![0-9])"
    );

    public RuleBasedStrengthEvaluator(
            PasswordDictionary dictionary
    ) {
        this.dictionaryAnalyzer = new DictionaryPatternAnalyzer(dictionary);
    }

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

        Map<PatternMatch, Double> repeatedPenalties =
                findRepeatedCharacterPenalties(password, alphabetSize);
        Map<PatternMatch, Double> datePenalties =
                findDatePenalties(password, alphabetSize);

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
                calculateTotalPenalty(allPenalties, length);

        // 4. Проверка повторения всего пароля
        double repeatedPasswordPenalty =
                calculateRepeatedPasswordPenalty(password, alphabetSize);

        double totalPenalty =
                Math.max(patternPenalty, repeatedPasswordPenalty);

        // 5. Итоговая оценочная сложность
        double finalEntropy = Math.max(0, baseEntropy - totalPenalty);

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

    private double calculateRepeatedPasswordPenalty(
            String password, int alphabetSize) {

        double repeatedPenalty = 0;
        int length = password.length();

        for (int size = 1; size <= length / 2; size++) {

            if (length % size != 0) {
                continue;
            }

            boolean repeated = true;

            for (int i = size; i < length; i++) {
                if (password.charAt(i) != password.charAt(i % size)) {
                    repeated = false;
                    break;
                }
            }

            if (repeated) {
                String group = password.substring(0, size);

                int groupAlphabetSize =  PasswordEntropyCalculator.calculateAlphabetSize(group);
                int repeatCount = length / size;

                double groupEntropy = PasswordEntropyCalculator.calculateBaseEntropy(group);

                Map<PatternMatch, Double> groupPenalties =
                        dictionaryAnalyzer.findPenalties(group, groupAlphabetSize);


                double dictionaryPenalty =
                        calculateTotalPenalty(groupPenalties, group.length());

                groupEntropy -= dictionaryPenalty;

                double repeatEntropy =
                        Math.log(repeatCount) / Math.log(2);

                double patternEntropy = groupEntropy + repeatEntropy;

                double baseEntropy =
                        length * Math.log(alphabetSize) / Math.log(2);

                repeatedPenalty = Math.max(0, baseEntropy - patternEntropy);

                break;
            }
        }

        return repeatedPenalty;
    }

    private static Map<PatternMatch, Double> findRepeatedCharacterPenalties(String password, int alphabetSize) {

        Map<PatternMatch, Double> penalties = new HashMap<>();

        int start = 0;
        int length = password.length();

        for (int i = 1; i <= length; i++) {

            if (i == length || password.charAt(i) != password.charAt(start)) {

                int repeatCount = i - start;

                if (repeatCount >= 4) {
                    double symbolEntropy =
                            Math.log(alphabetSize) / Math.log(2);

                    double repeatEntropy =
                            Math.log(repeatCount) / Math.log(2);

                    double penalty = Math.max(0,
                            (repeatCount - 1) * symbolEntropy - repeatEntropy
                    );

                    penalties.put(
                            new PatternMatch(start, repeatCount),
                            penalty
                    );
                }

                start = i;
            }
        }

        return penalties;
    }

    private static Map<PatternMatch, Double> findDatePenalties(
            String password, int alphabetSize) {

        Map<PatternMatch, Double> penalties = new HashMap<>();

        long dateCount = ChronoUnit.DAYS.between(
                LocalDate.of(1900, 1, 1),
                LocalDate.of(2100, 1, 1)
        );

        int formatCount = 4;

        double dateEntropy =
                Math.log(dateCount * formatCount) / Math.log(2);

        Matcher matcher = DATE_PATTERN.matcher(password);

        while (matcher.find()) {

            int day = Integer.parseInt(matcher.group(1));
            int month = Integer.parseInt(matcher.group(3));
            int year = Integer.parseInt(matcher.group(4));

            try {
                LocalDate.of(year, month, day);

                int start = matcher.start();
                int length = matcher.end() - start;

                double matchEntropy =
                        length * Math.log(alphabetSize) / Math.log(2);

                double penalty = Math.max(0, matchEntropy - dateEntropy);

                penalties.put(
                        new PatternMatch(start, length),
                        penalty
                );

            } catch (DateTimeException e) {
                // Некорректная календарная дата.
            }
        }

        return penalties;
    }


    private static double calculateTotalPenalty(Map<PatternMatch, Double> penalties, int length) {
        double[] dp = new double[length + 1];

        for (int i = 1; i <= length; i++) {
            dp[i] = dp[i - 1];

            for (Map.Entry<PatternMatch, Double> entry : penalties.entrySet()) {

                PatternMatch current = entry.getKey();
                double currentPenalty = entry.getValue();

                if (current.start() + current.length() == i) {
                    dp[i] = Math.max(
                            dp[i],
                            dp[current.start()] + currentPenalty
                    );
                }
            }
        }

        return dp[length];
    }


}

