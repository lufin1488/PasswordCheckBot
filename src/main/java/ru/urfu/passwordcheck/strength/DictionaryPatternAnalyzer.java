package ru.urfu.passwordcheck.strength;

import java.math.BigInteger;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Анализирует пароль на наличие словарных совпадений
 * с учётом регистра и типовых подстановок символов.
 */
final class DictionaryPatternAnalyzer {

    private final PasswordDictionary dictionary;

    /**
     * Создаёт анализатор на основе переданного словаря.
     *
     * @param dictionary словарь распространённых паролей
     * @throws NullPointerException если словарь равен null
     */
    DictionaryPatternAnalyzer(PasswordDictionary dictionary) {
        this.dictionary = Objects.requireNonNull(dictionary);
    }

    /**
     * Нормализует пароль, заменяя распространённые символьные
     * подстановки соответствующими буквами.
     *
     * <p>Выполняется перевод строки в нижний регистр и замена:
     * <ul>
     *     <li>{@code @} и {@code 4} на {@code a};</li>
     *     <li>{@code 0} на {@code o};</li>
     *     <li>{@code 3} на {@code e};</li>
     *     <li>{@code $} и {@code 5} на {@code s};</li>
     *     <li>{@code 7} на {@code t};</li>
     *     <li>{@code 1} на символ, переданный в параметре.</li>
     * </ul>
     *
     * @param password исходный пароль
     * @param oneReplacement символ, которым заменяется цифра {@code 1}
     * @return нормализованная строка
     */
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

    /**
     * Рассчитывает штраф за словарное совпадение с учётом
     * энтропии совпавшего фрагмента, размера словаря,
     * регистра и leet-подстановок.
     *
     * <p>Штраф определяется как разница между исходной
     * энтропией совпадения и оценочной энтропией его
     * словарного представления.
     *
     * <p>Отрицательное значение штрафа заменяется нулём.
     *
     * @param password исходный пароль
     * @param normalized нормализованный вариант пароля
     * @param match найденный словарный фрагмент
     * @param alphabetSize размер алфавита исходного пароля
     * @return рассчитанный штраф в битах
     */
    private double calculateDictionaryPenalty(String password, String normalized, PatternMatch match, int alphabetSize) {
        int dictionarySize = dictionary.size();
        double matchEntropy = match.length() * (Math.log(alphabetSize) / Math.log(2));
        double dictionaryEntropy = Math.log(dictionarySize) / Math.log(2);
        double leetEntropy = calculateLeetEntropy(password, normalized, match);
        double caseEntropy = calculateCaseEntropy(password, match);
        double penalty = Math.max(0, matchEntropy - dictionaryEntropy - caseEntropy - leetEntropy);
        return penalty;
    }

    /**
     * Находит словарные совпадения в пароле и рассчитывает
     * штрафы за каждое найденное совпадение.
     *
     * <p>Для поиска используются обычная нормализация пароля
     * и два варианта нормализации с leet-подстановкой.
     * Если несколько вариантов дают совпадение на одном интервале,
     * сохраняется максимальный штраф.
     *
     * @throws NullPointerException если пароль равен null
     * @param password исходный пароль
     * @param alphabetSize размер алфавита пароля
     * @return карта найденных совпадений и соответствующих штрафов
     */
    Map<PatternMatch, Double> findPenalties(String password, int alphabetSize) {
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

    /**
     * Определяет количество предусмотренных leet-подстановок
     * для указанной буквы.
     *
     * <p>Для букв {@code a} и {@code s} предусмотрено
     * по две альтернативы. Для букв {@code o}, {@code e},
     * {@code t}, {@code i} и {@code l} — по одной.
     * Для остальных символов альтернативы не учитываются.
     *
     * @param c символ для определения количества подстановок
     * @return количество возможных альтернатив символа
     */
    private static int countLeetAlternatives(char c) {
        return switch (Character.toLowerCase(c)) {
            case 'a', 's' -> 2;
            case 'o', 'e', 't', 'i', 'l' -> 1;
            default -> 0;
        };
    }

    /**
     * Подсчитывает количество возможных вариантов слова
     * с учётом допустимых leet-подстановок.
     *
     * <p>Для подсчёта используется динамическое программирование
     * с применением {@link BigInteger}, позволяющее работать
     * с большими количествами комбинаций без переполнения
     * целочисленных типов.
     *
     * <p>Учитываются варианты с количеством замен
     * от нуля до заданного максимума включительно.
     *
     * @param word исходное слово
     * @param maxSubstitutions максимальное количество замен
     * @return количество возможных вариантов слова
     */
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

    /**
     * Подсчитывает количество leet-подстановок,
     * выполненных в найденном фрагменте пароля.
     *
     * <p>Символы исходного пароля сравниваются
     * с соответствующими символами нормализованной строки.
     * Перед сравнением исходные символы переводятся
     * в нижний регистр.
     *
     * @param password исходный пароль
     * @param normalized нормализованный вариант пароля
     * @param match найденный фрагмент пароля
     * @return количество отличающихся символов в найденном фрагменте
     */
    private static int countLeetSubstitutions(String password, String normalized, PatternMatch match) {
        int count = 0;
        for (int i = match.start(); i < match.start() + match.length(); i++) {
            if (Character.toLowerCase(password.charAt(i)) != normalized.charAt(i)) {
                count += 1;
            }
        }
        return count;
    }

    /**
     * Рассчитывает энтропию, связанную с leet-подстановками
     * в найденном словарном совпадении.
     *
     * <p>Сначала определяется количество выполненных подстановок,
     * затем подсчитываются возможные варианты нормализованного
     * слова с использованием этих подстановок.
     *
     * <p>Итоговая энтропия рассчитывается как логарифм
     * по основанию 2 от количества возможных вариантов.
     *
     * @param password исходный пароль
     * @param normalized нормализованный вариант пароля
     * @param match найденный словарный фрагмент
     * @return оценочная энтропия leet-подстановок в битах
     */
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

    /**
     * Рассчитывает энтропию, связанную с использованием
     * заглавных и строчных букв в найденном словарном совпадении.
     *
     * <p>Подсчитывается количество букв каждого регистра.
     * Затем с помощью биномиальных коэффициентов определяется
     * количество возможных вариантов изменения регистра.
     *
     * <p>В расчёте учитываются варианты с минимальным количеством
     * изменений относительно полностью строчного или полностью
     * заглавного написания. Центральный вариант, если он существует,
     * учитывается только один раз.
     *
     * @param password исходный пароль
     * @param match найденный словарный фрагмент
     * @return оценочная энтропия регистра в битах
     */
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