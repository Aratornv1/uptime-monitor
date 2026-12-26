package com.uptimemonitor.web.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import com.uptimemonitor.net.TargetPolicy;
import com.uptimemonitor.web.admin.MonitorFormValidator.Result;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MonitorFormValidatorTest {

    private final MonitorFormValidator validator = new MonitorFormValidator(TargetPolicy.ALLOW_ALL);

    @ParameterizedTest
    @ValueSource(strings = {
        "", "example.com", "ftp://example.com", "https://", "http://exa mple.com", "http://example.com:70000",
        "https://user:secret@example.com", "javascript:alert(1)"
    })
    void rejectsAnInvalidAddress(String url) {
        assertEquals(Set.of("url"), wrongFields(new MonitorForm("Example", url, "60", "10", "2")));
    }

    @Test
    void namesEveryWrongField() {
        MonitorForm form = new MonitorForm("a\nb", "", "29", "21", "ten");

        assertEquals(Set.of("name", "url", "interval", "timeout", "failure_threshold"), wrongFields(form));
    }

    @ParameterizedTest
    @ValueSource(strings = {"https://example.com", "HTTP://localhost:8080/path?q=1", "https://[2606:4700::1111]/"})
    void acceptsAValidMonitor(String url) {
        assertInstanceOf(Result.Valid.class,
                validator.validate(1, new MonitorForm("Мій сайт", url, "30", "20", "10")));
    }

    private Set<String> wrongFields(MonitorForm form) {
        return assertInstanceOf(Result.Invalid.class, validator.validate(1, form)).errors().keySet();
    }
}
