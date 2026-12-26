package com.uptimemonitor.web.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.uptimemonitor.auth.LoginLimiter;
import com.uptimemonitor.auth.PasswordHash;
import com.uptimemonitor.config.AdminConfig;
import com.uptimemonitor.db.Database;
import com.uptimemonitor.db.TestDatabase;
import com.uptimemonitor.monitor.JdbcMonitorService;
import com.uptimemonitor.monitor.MonitorRepository;
import com.uptimemonitor.net.TargetPolicy;
import com.uptimemonitor.status.FailureQuery;
import com.uptimemonitor.web.Website;
import com.uptimemonitor.web.http.Response;
import java.time.Clock;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class LoginTest {

    private static final PasswordHash PASSWORD = PasswordHash.of("correct password".toCharArray());

    private final Database database = TestDatabase.migrated();
    private final Browser browser = new Browser(Website.create(new AdminRoutes(
            new AdminConfig(PASSWORD, true), Clock.systemUTC(), new JdbcMonitorService(database), new FailureQuery(database), TargetPolicy.ALLOW_ALL)));

    @AfterEach
    void closeDatabase() {
        database.close();
    }

    @Test
    void protectsTheAdminArea() {
        Response response = browser.get("/admin");

        assertEquals(303, response.status());
        assertEquals("/login", response.headers().get("Location"));
        assertEquals(403, browser.post("/logout", Map.of()).status());
    }

    @Test
    void logsInAndOut() {
        Response login = logIn("correct password");

        assertEquals(303, login.status());
        String cookie = login.headers().get("Set-Cookie");
        assertTrue(cookie.startsWith("__Host-session="));
        assertTrue(cookie.contains("; HttpOnly; SameSite=Lax; Secure"));

        Response admin = browser.get("/admin");
        assertEquals(200, admin.status());
        assertEquals("no-store", admin.headers().get("Cache-Control"));

        assertEquals(403, browser.post("/logout", Map.of("csrf_token", "wrong")).status());
        assertEquals(200, browser.get("/admin").status());

        assertEquals(303, browser.post("/logout", Map.of()).status());
        assertEquals(303, browser.get("/admin").status());
    }

    @Test
    void createsANewSessionIdForEveryLogin() {
        String first = logIn("correct password").headers().get("Set-Cookie");
        String second = logIn("correct password").headers().get("Set-Cookie");

        assertTrue(!first.equals(second));
    }

    @Test
    void limitsAttempts() {
        for (int i = 0; i < LoginLimiter.MAX_ATTEMPTS; i++) {
            assertEquals(422, logIn("wrong password").status());
        }

        Response blocked = logIn("correct password");
        assertEquals(429, blocked.status());
        assertEquals("900", blocked.headers().get("Retry-After"));
    }

    private Response logIn(String password) {
        return browser.post("/login", Map.of("password", password));
    }
}
