package ru.urfu.passwordcheck.strength;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Анализатор предсказуемых шаблонов пароля.
 */
final class PasswordPatternAnalyzer {

    private final DictionaryPatternAnalyzer dictionaryAnalyzer;

    private static final Pattern DATE_PATTERN = Pattern.compile(
            "(?<![0-9])([0-9]{2})([./-]?)([0-9]{2})\\2((?:19|20)[0-9]{2})(?![0-9])"
    );

    /**
     * @param dictionaryAnalyzer анализатор словарных совпадений
     * @throws NullPointerException если анализатор равен null
     */
    PasswordPatternAnalyzer(
            DictionaryPatternAnalyzer dictionaryAnalyzer) {
        this.dictionaryAnalyzer =
                Objects.requireNonNull(dictionaryAnalyzer);
    }

    record PatternPenalties(
            Map<PatternMatch, Double> repeatedPenalties,
            Map<PatternMatch, Double> datePenalties
    ) {
    }

    /**
     * @param password проверенный пароль
     * @param alphabetSize размер алфавита
     * @return штрафы за повторения символов и даты
     */
    PatternPenalties findPenalties(
            String password, int alphabetSize) {

        return new PatternPenalties(
                findRepeatedCharacterPenalties(password, alphabetSize),
                findDatePenalties(password, alphabetSize)
        );
    }

    private Map<PatternMatch, Double> findRepeatedCharacterPenalties(
            String password, int alphabetSize) {

        Map<PatternMatch, Double> penalties = new HashMap<>();

        int start = 0;
        int length = password.length();

        for (int i = 1; i <= length; i++) {

            if (i == length
                    || password.charAt(i) != password.charAt(start)) {

                int repeatCount = i - start;

                if (repeatCount >= 4) {
                    double symbolEntropy =
                            Math.log(alphabetSize) / Math.log(2);

                    double repeatEntropy =
                            Math.log(repeatCount) / Math.log(2);

                    double penalty = Math.max(0,
                            (repeatCount - 1) * symbolEntropy
                                    - repeatEntropy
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

    private Map<PatternMatch, Double> findDatePenalties(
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

                double penalty =
                        Math.max(0, matchEntropy - dateEntropy);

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

    /**
     * @param password проверенный пароль
     * @param alphabetSize размер алфавита
     * @return штраф за повторяющиеся группы символов
     */
    double calculateRepeatedPasswordPenalty(
            String password, int alphabetSize) {

        double repeatedPenalty = 0;
        int length = password.length();

        for (int size = 1; size <= length / 2; size++) {

            if (length % size != 0) {
                continue;
            }

            boolean repeated = true;

            for (int i = size; i < length; i++) {
                if (password.charAt(i)
                        != password.charAt(i % size)) {
                    repeated = false;
                    break;
                }
            }

            if (repeated) {
                String group = password.substring(0, size);

                int groupAlphabetSize =
                        PasswordEntropyCalculator
                                .calculateAlphabetSize(group);

                int repeatCount = length / size;

                double groupEntropy =
                        PasswordEntropyCalculator
                                .calculateBaseEntropy(group);

                Map<PatternMatch, Double> groupPenalties =
                        dictionaryAnalyzer.findPenalties(
                                group, groupAlphabetSize
                        );

                double dictionaryPenalty =
                        calculateTotalPenalty(
                                groupPenalties, group.length()
                        );

                groupEntropy -= dictionaryPenalty;

                double repeatEntropy =
                        Math.log(repeatCount) / Math.log(2);

                double patternEntropy = groupEntropy + repeatEntropy;

                double baseEntropy =
                        length * Math.log(alphabetSize) / Math.log(2);

                repeatedPenalty =
                        Math.max(0, baseEntropy - patternEntropy);

                break;
            }
        }

        return repeatedPenalty;
    }

    /**
     * @param penalties совпадения и соответствующие штрафы
     * @param length длина строки
     * @return максимальный штраф по непересекающимся совпадениям
     */
    double calculateTotalPenalty(
            Map<PatternMatch, Double> penalties, int length) {

        double[] dp = new double[length + 1];

        for (int i = 1; i <= length; i++) {

            dp[i] = dp[i - 1];

            for (Map.Entry<PatternMatch, Double> entry
                    : penalties.entrySet()) {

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