package ru.urfu.passwordcheck.command.impl;

import ru.urfu.passwordcheck.command.Command;
import ru.urfu.passwordcheck.command.Request;
import ru.urfu.passwordcheck.command.Response;
import ru.urfu.passwordcheck.strength.StrengthEvaluator;
import ru.urfu.passwordcheck.strength.StrengthResult;

import java.util.Locale;
import java.util.Objects;

/**
 * Команда {@code /strength}: оценивает стойкость пароля.
 *
 * <p>Показывает баллы от 0 до 100, сложность в битах, сколько примерно
 * займёт подбор на трёх скоростях и что в пароле слабое.
 */
public final class StrengthCommand implements Command {

    private final StrengthEvaluator evaluator;

    private static final double ONLINE_SPEED = 10;
    private static final double SLOW_HASH_SPEED = 10_000;
    private static final double FAST_HASH_SPEED = 10_000_000_000.0;

    private static final Locale RU = Locale.forLanguageTag("ru-RU");

    /**
     * Создаёт команду.
     *
     * @param evaluator оценщик стойкости
     * @throws NullPointerException если оценщик {@code null}
     */
    public StrengthCommand(StrengthEvaluator evaluator) {
        this.evaluator = Objects.requireNonNull(evaluator);
    }

    @Override
    public String name() {
        return "strength";
    }

    @Override
    public String description() {
        return "Оценка стойкости пароля";
    }

    @Override
    public String usage() {
        return "/strength <пароль>";
    }

    @Override
    public String help() {
        return """
                Оценка стойкости пароля по шкале от 0 до 100.
                
                Использование:
                /strength <пароль>
                
                Проверяются длина, состав, словарные совпадения,
                типовые подстановки, повторения и даты.
                
                Поддерживаются печатные ASCII-символы.
                Время подбора рассчитывается приблизительно.
                """;
    }

    /**
     * Оценивает пароль из единственного аргумента.
     *
     * @param request запрос пользователя
     * @return оценка или сообщение об ошибке, если пароля нет,
     *         аргументов несколько или в пароле неподдерживаемые символы
     */
    @Override
    public Response execute(Request request) {

        if (request.args().size() != 1
                || request.args().getFirst().isEmpty()) {
            return new Response(
                    "Укажите один тестовый пароль.\n" + usage()
            );
        }

        String password = request.args().getFirst();

        try {
            StrengthResult result = evaluator.evaluate(password);

            StringBuilder answer = new StringBuilder();

            answer.append("Оценка стойкости пароля:\n\n");

            answer.append("Баллы: ")
                    .append(result.score())
                    .append("/100\n");

            answer.append("Оценочная сложность: ")
                    .append(String.format(RU, "%.2f", result.entropy()))
                    .append(" бит\n");

            answer.append("\nПриблизительное время подбора:\n");

            answer.append("• Онлайн (10 попыток/с): ")
                    .append(formatCrackTime(
                            result.estimatedCrackSeconds(ONLINE_SPEED)))
                    .append("\n");

            answer.append("• Медленный хеш (10 тыс. попыток/с): ")
                    .append(formatCrackTime(
                            result.estimatedCrackSeconds(SLOW_HASH_SPEED)))
                    .append("\n");

            answer.append("• Быстрый хеш (10 млрд попыток/с): ")
                    .append(formatCrackTime(
                            result.estimatedCrackSeconds(FAST_HASH_SPEED)))
                    .append("\n");

            answer.append("\nРезультаты анализа:\n");

            for (String reason : result.reasons()) {
                answer.append("• ").append(reason).append("\n");
            }

            answer.append(
                    "\nВремя рассчитано для условных скоростей подбора."
            );


            return new Response(answer.toString());

        } catch (IllegalArgumentException e) {
            return new Response(
                    "Некорректный пароль или неподдерживаемые символы."
            );
        } catch (RuntimeException e) {
            return new Response(
                    "Не удалось оценить стойкость пароля."
            );
        }
    }

    /**
     * Переводит время подбора в понятные единицы:
     * секунды, минуты, часы, дни или годы.
     *
     * @param seconds время в секундах
     * @return время текстом
     */
    private static String formatCrackTime(double seconds) {

        if (Double.isInfinite(seconds)) {
            return "За пределами расчётного диапазона";
        }

        if (Double.isNaN(seconds) || seconds < 0) {
            return "Не удалось рассчитать";
        }

        if (seconds < 1) {
            return "Менее секунды";
        }

        if (seconds < 60) {
            return String.format(RU, "%.2f сек.", seconds);
        }

        if (seconds < 3600) {
            return String.format(RU, "%.2f мин.", seconds / 60);
        }

        if (seconds < 86400) {
            return String.format(RU, "%.2f ч.", seconds / 3600);
        }

        if (seconds < 31_536_000) {
            return String.format(RU, "%.2f дн.", seconds / 86400);
        }

        double years = seconds / 31_536_000;

        if (years >= 1_000_000_000) {
            return String.format(RU, "%.2e лет", years);
        }

        return String.format(RU, "%,.2f лет", years);
    }
}
