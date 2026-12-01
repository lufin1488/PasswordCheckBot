package ru.urfu.passwordcheck.command.impl;

import ru.urfu.passwordcheck.command.Command;
import ru.urfu.passwordcheck.command.Request;
import ru.urfu.passwordcheck.command.Response;
import ru.urfu.passwordcheck.strength.StrengthEvaluator;
import ru.urfu.passwordcheck.strength.StrengthResult;

import java.util.Objects;

public final class StrengthCommand implements Command {

    private final StrengthEvaluator evaluator;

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
                Оценка стойкости пароля.

                Использование:
                /strength <пароль>

                Проверяются длина, состав, словарные слова,
                повторения и распространённые комбинации.

                Не отправляйте действующие пароли:
                сообщения боту не имеют сквозного шифрования.
                """;
    }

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

            String level = switch (result.level()) {
                case WEAK -> "Слабый";
                case MEDIUM -> "Средний";
                case STRONG -> "Сильный";
            };

            StringBuilder answer = new StringBuilder();

            answer.append("Оценка стойкости пароля:\n");
            answer.append("Уровень: ").append(level).append("\n");
            answer.append("\nПричины:\n");

            for (String reason : result.reasons()) {
                answer.append("• ").append(reason).append("\n");
            }

            answer.append(
                    "\nНе отправляйте действующие пароли в Telegram."
            );

            return new Response(answer.toString());

        } catch (RuntimeException exception) {
            return new Response(
                    "Не удалось оценить стойкость пароля."
            );
        }
    }
}