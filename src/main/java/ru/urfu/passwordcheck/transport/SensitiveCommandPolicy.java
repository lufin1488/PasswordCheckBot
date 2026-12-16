package ru.urfu.passwordcheck.transport;

import java.util.Locale;
import java.util.Set;

/**
 * Определяет сообщения, содержащие конфиденциальные данные.
 */
public final class SensitiveCommandPolicy {

    private static final Set<String> SENSITIVE_COMMANDS =
            Set.of("/check", "/strength");

    private SensitiveCommandPolicy() {
    }

    /**
     * Проверяет необходимость удаления сообщения.
     *
     * @param text входящее сообщение
     * @return true, если сообщение содержит секретную команду с аргументами
     */
    public static boolean shouldDelete(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }

        String[] parts = text.strip().split("\\s+", 2);

        if (parts.length < 2) {
            return false;
        }

        String command = parts[0].toLowerCase(Locale.ROOT);
        int mentionIndex = command.indexOf('@');

        if (mentionIndex >= 0) {
            command = command.substring(0, mentionIndex);
        }

        return SENSITIVE_COMMANDS.contains(command);
    }
}