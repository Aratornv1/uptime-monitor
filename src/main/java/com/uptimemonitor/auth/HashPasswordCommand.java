package com.uptimemonitor.auth;

import java.io.Console;
import java.nio.CharBuffer;
import java.util.Arrays;

/** Asks for a password and prints the line for the configuration file. */
public final class HashPasswordCommand {

    public static final String NAME = "hash-password";

    static final int MIN_LENGTH = 12;

    private HashPasswordCommand() {
    }

    public static void run() {
        Console console = System.console();
        if (console == null || !console.isTerminal()) {
            throw new IllegalArgumentException("Run " + NAME + " in a terminal, so the password stays hidden");
        }
        char[] password = console.readPassword("New admin password: ");
        char[] repeated = console.readPassword("Repeat the password: ");
        System.out.println("ADMIN_PASSWORD_HASH=" + hash(password, repeated).encode());
    }

    static PasswordHash hash(char[] password, char[] repeated) {
        if (password == null || password.length < MIN_LENGTH) {
            throw new IllegalArgumentException("The password must have at least " + MIN_LENGTH + " characters");
        }
        // A terminal, above all on Windows, can read other characters differently from the browser.
        // The hash would then never match the password that is typed on the login page.
        if (!CharBuffer.wrap(password).chars().allMatch(c -> c >= ' ' && c <= '~')) {
            throw new IllegalArgumentException("Use only Latin letters, digits, and symbols such as !?-_");
        }
        if (!Arrays.equals(password, repeated)) {
            throw new IllegalArgumentException("The passwords are different");
        }
        return PasswordHash.of(password);
    }
}
