package com.uptimemonitor.web.admin;

import com.uptimemonitor.monitor.Monitor;
import com.uptimemonitor.net.TargetPolicy;
import com.uptimemonitor.net.TargetPolicy.Verdict;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/** Checks every field of the form, so the admin can fix all mistakes at once. */
final class MonitorFormValidator {

    /** Either a monitor or the messages for the wrong fields. */
    sealed interface Result {
        record Valid(Monitor monitor) implements Result {
        }

        record Invalid(Map<String, String> errors) implements Result {
        }
    }

    private static final int MAX_PORT = 65_535;

    private final TargetPolicy policy;

    MonitorFormValidator(TargetPolicy policy) {
        this.policy = policy;
    }

    Result validate(long id, MonitorForm form) {
        Map<String, String> errors = new HashMap<>();
        checkName(form.name(), errors);
        URI url = readUrl(form.url(), errors);
        int interval = readNumber(form.interval(), MonitorForm.INTERVAL,
                (int) Monitor.MIN_INTERVAL.toSeconds(), (int) Monitor.MAX_INTERVAL.toSeconds(), errors);
        int timeout = readNumber(form.timeout(), MonitorForm.TIMEOUT,
                (int) Monitor.MIN_TIMEOUT.toSeconds(), (int) Monitor.MAX_TIMEOUT.toSeconds(), errors);
        int threshold = readNumber(form.failureThreshold(), MonitorForm.THRESHOLD,
                Monitor.MIN_FAILURE_THRESHOLD, Monitor.MAX_FAILURE_THRESHOLD, errors);
        if (!errors.isEmpty()) {
            return new Result.Invalid(errors);
        }
        return new Result.Valid(new Monitor(
                id, form.name(), url, Duration.ofSeconds(interval), Duration.ofSeconds(timeout), threshold));
    }

    private static void checkName(String name, Map<String, String> errors) {
        if (name.isEmpty() || name.length() > Monitor.MAX_NAME_LENGTH) {
            errors.put(MonitorForm.NAME, "Enter 1 to " + Monitor.MAX_NAME_LENGTH + " characters.");
        } else if (name.chars().anyMatch(Character::isISOControl)) {
            errors.put(MonitorForm.NAME, "Remove line breaks and other control characters.");
        }
    }

    /** Returns the URL, or {@code null} after adding a message. */
    private URI readUrl(String text, Map<String, String> errors) {
        String problem;
        try {
            URI url = new URI(text);
            boolean http = "http".equalsIgnoreCase(url.getScheme()) || "https".equalsIgnoreCase(url.getScheme());
            if (text.length() > Monitor.MAX_URL_LENGTH) {
                problem = "Use at most " + Monitor.MAX_URL_LENGTH + " characters.";
            } else if (!http || url.getHost() == null || url.getPort() > MAX_PORT) {
                problem = "Enter an address such as https://example.com.";
            } else if (url.getRawUserInfo() != null) {
                problem = "Remove the user name and password from the address.";
            } else if (policy.check(url.getHost()) == Verdict.BLOCKED) {
                // A name without an address is accepted: the site may be down right now.
                problem = "This address is in a private network, so it cannot be monitored.";
            } else {
                return url;
            }
        } catch (URISyntaxException e) {
            problem = "Enter an address such as https://example.com.";
        }
        errors.put(MonitorForm.URL, problem);
        return null;
    }

    private static int readNumber(String text, String field, int min, int max, Map<String, String> errors) {
        try {
            int number = Integer.parseInt(text);
            if (number >= min && number <= max) {
                return number;
            }
        } catch (NumberFormatException e) {
            // Reported below together with numbers outside the range.
        }
        errors.put(field, "Enter a whole number from " + min + " to " + max + ".");
        return 0;
    }
}
