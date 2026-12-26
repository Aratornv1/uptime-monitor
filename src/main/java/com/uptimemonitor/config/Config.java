package com.uptimemonitor.config;

import com.uptimemonitor.auth.PasswordHash;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/** The settings of the service, read from environment variables. */
public record Config(DatabaseConfig database, WebConfig web, AdminConfig admin, CheckConfig checks,
        Optional<TelegramConfig> telegram) {

    private static final String JDBC_PREFIX = "jdbc:postgresql:";
    private static final Pattern BOT_TOKEN = Pattern.compile("\\d+:[A-Za-z0-9_-]+");

    /**
     * Reads the settings and reports every problem at once.
     *
     * @throws ConfigException if a variable is missing or invalid
     */
    public static Config from(Map<String, String> variables) {
        Environment environment = new Environment(variables);
        Config config = new Config(readDatabase(environment), readWeb(environment), readAdmin(environment),
                new CheckConfig(environment.optionalBoolean("ALLOW_PRIVATE_TARGETS", false)),
                readTelegram(environment));
        environment.check();
        return config;
    }

    private static DatabaseConfig readDatabase(Environment environment) {
        String url = environment.required("DATABASE_URL");
        // The value is not repeated in the message because a JDBC URL can contain a password.
        if (!url.isEmpty() && !url.startsWith(JDBC_PREFIX)) {
            environment.addProblem("DATABASE_URL must start with " + JDBC_PREFIX);
        }
        return new DatabaseConfig(
                url, environment.required("DATABASE_USER"), environment.required("DATABASE_PASSWORD"));
    }

    private static WebConfig readWeb(Environment environment) {
        return new WebConfig(
                environment.optional("HOST", "127.0.0.1"), environment.optionalInt("PORT", 8080, 1, 65_535),
                environment.optionalBoolean("BEHIND_PROXY", false));
    }

    private static AdminConfig readAdmin(Environment environment) {
        String text = environment.required("ADMIN_PASSWORD_HASH");
        boolean secureCookie = environment.optionalBoolean("COOKIE_SECURE", true);
        PasswordHash hash = null;
        try {
            hash = text.isEmpty() ? null : PasswordHash.parse(text);
        } catch (IllegalArgumentException e) {
            environment.addProblem("ADMIN_PASSWORD_HASH is not valid; create it with the hash-password command");
        }
        return new AdminConfig(hash, secureCookie);
    }

    private static Optional<TelegramConfig> readTelegram(Environment environment) {
        String token = environment.optional("TELEGRAM_BOT_TOKEN", "");
        String chatId = environment.optional("TELEGRAM_CHAT_ID", "");
        if (token.isEmpty() && chatId.isEmpty()) {
            return Optional.empty();
        }
        if (token.isEmpty() || chatId.isEmpty()) {
            environment.addProblem("TELEGRAM_BOT_TOKEN and TELEGRAM_CHAT_ID must be set together");
        } else if (!BOT_TOKEN.matcher(token).matches()) {
            environment.addProblem("TELEGRAM_BOT_TOKEN does not look like a token from @BotFather");
        }
        return Optional.of(new TelegramConfig(token, chatId));
    }
}
