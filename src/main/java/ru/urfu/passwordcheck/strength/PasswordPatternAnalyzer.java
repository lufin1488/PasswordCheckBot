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
 * Ищет в пароле предсказуемые куски, кроме словарных слов:
 * повторы одного символа, даты и пароль из повторяющейся группы.
 * За каждый такой кусок считает штраф — на сколько бит он
 * ослабляет пароль.
 */
final class PasswordPatternAnalyzer {

    private final DictionaryPatternAnalyzer dictionaryAnalyzer;

    private static final Pattern DATE_PATTERN = Pattern.compile(
            "(?<![0-9])([0-9]{2})([./-]?)([0-9]{2})\\2((?:19|20)[0-9]{2})(?![0-9])"
    );

    /**
     * Создаёт анализатор.
     *
     * @param dictionaryAnalyzer анализатор словаря, нужен,
     *                           чтобы проверить повторяющуюся группу
     * @throws NullPointerException если анализатор {@code null}
     */
    PasswordPatternAnalyzer(
            DictionaryPatternAnalyzer dictionaryAnalyzer) {
        this.dictionaryAnalyzer =
                Objects.requireNonNull(dictionaryAnalyzer);
    }

    /**
     * Штрафы за найденные куски.
     *
     * @param repeatedPenalties штрафы за повторы одного символа
     * @param datePenalties штрафы за даты
     */
    record PatternPenalties(
            Map<PatternMatch, Double> repeatedPenalties,
            Map<PatternMatch, Double> datePenalties
    ) {
    }

    /**
     * Ищет повторы одного символа и даты.
     *
     * @param password пароль
     * @param alphabetSize размер алфавита пароля
     * @return штрафы за найденное
     */
    PatternPenalties findPenalties(
            String password, int alphabetSize) {

        return new PatternPenalties(
                findRepeatedCharacterPenalties(password, alphabetSize),
                findDatePenalties(password, alphabetSize)
        );
    }

    /**
     * Ищет 4 и больше одинаковых символов подряд.
     *
     * @param password пароль
     * @param alphabetSize размер алфавита пароля
     * @return штрафы за найденные повторы
     */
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

    /**
     * Ищет настоящие даты вида ДДММГГГГ, через {@code .}, {@code -},
     * {@code /} или слитно. Годы с 1900 по 2099.
     *
     * @param password пароль
     * @param alphabetSize размер алфавита пароля
     * @return штрафы за найденные даты
     */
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
     * Проверяет, не состоит ли весь пароль из одной повторяющейся
     * группы, например {@code abcabcabc}.
     *
     * @param password пароль
     * @param alphabetSize размер алфавита пароля
     * @return штраф в битах или {@code 0}, если повтора нет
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
     * Выбирает непересекающиеся куски с самым большим общим штрафом,
     * чтобы одни и те же символы не штрафовались дважды.
     *
     * @param penalties найденные куски и штрафы за них
     * @param length длина пароля
     * @return общий штраф в битах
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
