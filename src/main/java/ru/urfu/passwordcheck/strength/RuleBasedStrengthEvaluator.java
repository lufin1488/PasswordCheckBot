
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

    private final PasswordDictionary dictionary;

    private static final int DIGITS_SIZE = 10;
    private static final int UPPERCASE_SIZE = 26;
    private static final int LOWERCASE_SIZE = 26;
    private static final int SYMBOLS_SIZE = 33;


    private static final Pattern DATE_PATTERN = Pattern.compile(
            "(?<![0-9])([0-9]{2})([./-]?)([0-9]{2})\\2((?:19|20)[0-9]{2})(?![0-9])"
    );

    public RuleBasedStrengthEvaluator(
            PasswordDictionary dictionary
    ) {
        this.dictionary = Objects.requireNonNull(dictionary);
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
        int alphabetSize = calculateAlphabetSize(password);
        double baseEntropy = calculateBaseEntropy(password);

        // 1. Поиск шаблонов
        Map<PatternMatch, Double> dictionaryPenalties =
                findDictionaryPenalties(password, alphabetSize);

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

    private static int calculateAlphabetSize(String password) {
        boolean hasLowercase = false;
        boolean hasUppercase = false;
        boolean hasDigits = false;
        boolean hasSymbols = false;


        for (char c : password.toCharArray()) {
            if ((int) c < 32 || (int) c > 126) {
                throw new IllegalArgumentException("Некорректный символ");
            }
            if (Character.isLowerCase(c)) {
                hasLowercase = true;
            }

            if (Character.isUpperCase(c)) {
                hasUppercase = true;
            }

            if (Character.isDigit(c)) {
                hasDigits = true;
            }

            if (!Character.isLetterOrDigit(c)) {
                hasSymbols = true;
            }
        }
        return (hasLowercase ? LOWERCASE_SIZE : 0)
                + (hasUppercase ? UPPERCASE_SIZE : 0)
                + (hasDigits ? DIGITS_SIZE : 0)
                + (hasSymbols ? SYMBOLS_SIZE : 0);
    }

    private static double calculateBaseEntropy(String password) {
        int length = password.length();
        int power = calculateAlphabetSize(password);

        double entropy = length * (Math.log(power) / Math.log(2));
        return entropy;
    }

    private static String normalizeLeet(
            String password, char oneReplacement
    ) {
        return password.toLowerCase(Locale.ROOT)
                .replace('@', 'a')
                .replace('4', 'a')
                .replace('0', 'o')
                .replace('3', 'e')
                .replace('$', 's')
                .replace('5', 's')
                .replace('7', 't')
                .replace('1', oneReplacement);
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

                int groupAlphabetSize = calculateAlphabetSize(group);
                int repeatCount = length / size;

                double groupEntropy = calculateBaseEntropy(group);

                Map<PatternMatch, Double> groupPenalties =
                        findDictionaryPenalties(group, groupAlphabetSize);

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

    private double calculateDictionaryPenalty(String password, String normalized, PatternMatch match, int alphabetSize) {
        int dictionarySize = dictionary.size();
        double matchEntropy = match.length() * (Math.log(alphabetSize) / Math.log(2));
        double dictionaryEntropy = Math.log(dictionarySize) / Math.log(2);
        double leetEntropy = calculateLeetEntropy(password, normalized, match);
        double caseEntropy = calculateCaseEntropy(password, match);
        double penalty = Math.max(0, matchEntropy - dictionaryEntropy - caseEntropy - leetEntropy);
        return penalty;
    }

    private Map<PatternMatch, Double> findDictionaryPenalties(String password, int alphabetSize) {
        List<String> variants = List.of(
                password.toLowerCase(Locale.ROOT),
                normalizeLeet(password, 'i'),
                normalizeLeet(password, 'l')
        );

        Map<PatternMatch, Double> penalties = new HashMap<>();


        for (String variant : variants) {
            List<PatternMatch> matches = dictionary.findMatches(variant);

            for (PatternMatch match : matches) {
                double penalty = calculateDictionaryPenalty(
                        password, variant, match, alphabetSize
                );

                double previousPenalty = penalties.getOrDefault(match, 0.0);

                penalties.put(match, Math.max(previousPenalty, penalty));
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

    private static int countLeetAlternatives(char c) {
        return switch (Character.toLowerCase(c)) {
            case 'a', 's' -> 2;
            case 'o', 'e', 't', 'i', 'l' -> 1;
            default -> 0;
        };
    }

    private static BigInteger countLeetVariants(
            String word, int maxSubstitutions) {

        BigInteger[] dp = new BigInteger[maxSubstitutions + 1];
        Arrays.fill(dp, BigInteger.ZERO);
        dp[0] = BigInteger.ONE;

        for (char c : word.toCharArray()) {
            int leetCount = countLeetAlternatives(c);

            for (int i = maxSubstitutions; i >= 1; i--) {
                dp[i] = dp[i].add(
                        dp[i - 1].multiply(BigInteger.valueOf(leetCount))
                );
            }
        }

        BigInteger sum = BigInteger.ZERO;

        for (BigInteger value : dp) {
            sum = sum.add(value);
        }

        return sum;
    }

    private static int countLeetSubstitutions(String password, String normalized, PatternMatch match) {
        int count = 0;
        for (int i = match.start(); i < match.start() + match.length(); i++) {
            if (Character.toLowerCase(password.charAt(i)) != normalized.charAt(i)) {
                count += 1;
            }
        }
        return count;
    }

    private static double calculateLeetEntropy(String password, String normalized, PatternMatch match) {
        int countLeet = countLeetSubstitutions(password, normalized, match);
        String word = normalized.substring(
                match.start(),
                match.start() + match.length()
        );
        BigInteger finalCount = countLeetVariants(word, countLeet);
        double entropy = Math.log(finalCount.doubleValue()) / Math.log(2);
        return entropy;
    }

    private static double calculateCaseEntropy(
            String password, PatternMatch match) {

        int countUpper = 0;
        int countLower = 0;

        for (int i = match.start(); i < match.start() + match.length(); i++) {
            if (Character.isLowerCase(password.charAt(i))) {
                countLower++;
            } else if (Character.isUpperCase(password.charAt(i))) {
                countUpper++;
            }
        }

        int n = countLower + countUpper;
        int k = Math.min(countLower, countUpper);

        if (n == 0) {
            return 0;
        }

        BigInteger combinations = BigInteger.ONE;
        BigInteger sum = BigInteger.TWO;

        for (int i = 1; i <= k; i++) {
            combinations = combinations
                    .multiply(BigInteger.valueOf(n - i + 1))
                    .divide(BigInteger.valueOf(i));

            if (2 * i == n) {
                sum = sum.add(combinations);
            } else {
                sum = sum.add(combinations.multiply(BigInteger.TWO));
            }
        }

        return Math.log(sum.doubleValue()) / Math.log(2);
    }
}

