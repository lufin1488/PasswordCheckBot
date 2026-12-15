package ru.urfu.passwordcheck.transport;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SensitiveCommandPolicyTest {

    @Test
    void detectsStrengthCommandWithPassword() {
        assertTrue(SensitiveCommandPolicy.shouldDelete("/strength test123"));
    }

    @Test
    void detectsCheckCommandWithPassword() {
        assertTrue(SensitiveCommandPolicy.shouldDelete("/check test123"));
    }

    @Test
    void ignoresCommandsWithoutArguments() {
        assertFalse(SensitiveCommandPolicy.shouldDelete("/strength"));
        assertFalse(SensitiveCommandPolicy.shouldDelete("/check"));
        assertFalse(SensitiveCommandPolicy.shouldDelete("/check   "));
    }

    @Test
    void ignoresRegularCommands() {
        assertFalse(SensitiveCommandPolicy.shouldDelete("/gen 16"));
        assertFalse(SensitiveCommandPolicy.shouldDelete("/help"));
        assertFalse(SensitiveCommandPolicy.shouldDelete("/start"));
        assertFalse(SensitiveCommandPolicy.shouldDelete("/services add GitHub"));
    }

    @Test
    void ignoresNullAndBlankMessages() {
        assertFalse(SensitiveCommandPolicy.shouldDelete(null));
        assertFalse(SensitiveCommandPolicy.shouldDelete(""));
        assertFalse(SensitiveCommandPolicy.shouldDelete("   "));
    }

    @Test
    void handlesBotMention() {
        assertTrue(SensitiveCommandPolicy.shouldDelete(
                "/check@PasswordCheckBot test123"));
    }

    @Test
    void handlesUppercaseCommand() {
        assertTrue(SensitiveCommandPolicy.shouldDelete("/CHECK test123"));
    }

    @Test
    void handlesExtraWhitespace() {
        assertTrue(SensitiveCommandPolicy.shouldDelete("  /check   test123  "));
    }

    @Test
    void ignoresSimilarCommands() {
        assertFalse(SensitiveCommandPolicy.shouldDelete("/checker test123"));
        assertFalse(SensitiveCommandPolicy.shouldDelete("/strengthen test123"));
    }

    @Test
    void detectsSensitiveCommandWithMultipleArguments() {
        assertTrue(SensitiveCommandPolicy.shouldDelete("/check test123 extra"));
    }
}