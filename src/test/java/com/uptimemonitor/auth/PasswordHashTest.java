package com.uptimemonitor.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PasswordHashTest {

    @Test
    void acceptsOnlyTheCorrectPassword() {
        PasswordHash hash = PasswordHash.parse(PasswordHash.of("пароль password".toCharArray()).encode());

        assertTrue(hash.matches("пароль password".toCharArray()));
        assertFalse(hash.matches("пароль Password".toCharArray()));
        assertFalse(hash.matches(new char[0]));
    }

    @Test
    void usesANewSaltEveryTime() {
        char[] password = "same password".toCharArray();

        assertNotEquals(PasswordHash.of(password).encode(), PasswordHash.of(password).encode());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "password", "md5:1:AAAA:AAAA", "pbkdf2-sha256:1:AAAAAAAAAAAAAAAAAAAAAA:AAAA",
        "pbkdf2-sha256:many:AAAA:AAAA", "pbkdf2-sha256:600000:**:**"})
    void rejectsInvalidText(String text) {
        assertThrows(IllegalArgumentException.class, () -> PasswordHash.parse(text));
    }

    @Test
    void theCommandChecksTheNewPassword() {
        char[] valid = "long enough password".toCharArray();

        assertEquals("The password must have at least 12 characters", error("short".toCharArray(), "short".toCharArray()));
        assertEquals("The passwords are different", error(valid, "another password".toCharArray()));
        assertTrue(HashPasswordCommand.hash(valid, valid.clone()).matches(valid));
    }

    private static String error(char[] password, char[] repeated) {
        return assertThrows(IllegalArgumentException.class,
                () -> HashPasswordCommand.hash(password, repeated)).getMessage();
    }

    @Test
    void acceptsOnlyCharactersThatEveryTerminalReadsAlike() {
        // Ukrainian letters, a tab, and a letter with an accent
        for (String password : new String[] {"пароль із літерами", "password\twith tab", "pássword 12345"}) {
            char[] typed = password.toCharArray();

            assertThrows(IllegalArgumentException.class, () -> HashPasswordCommand.hash(typed, typed.clone()));
        }
    }
}
