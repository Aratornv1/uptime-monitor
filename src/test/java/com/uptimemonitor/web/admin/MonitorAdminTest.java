package com.uptimemonitor.web.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.uptimemonitor.auth.PasswordHash;
import com.uptimemonitor.config.AdminConfig;
import com.uptimemonitor.db.Database;
import com.uptimemonitor.db.TestDatabase;
import com.uptimemonitor.monitor.JdbcMonitorService;
import com.uptimemonitor.monitor.Monitor;
import com.uptimemonitor.monitor.MonitorRepository;
import com.uptimemonitor.net.PublicOnlyPolicy;
import com.uptimemonitor.net.TargetPolicy;
import com.uptimemonitor.status.FailureQuery;
import com.uptimemonitor.web.Website;
import com.uptimemonitor.web.http.Response;
import java.net.InetAddress;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MonitorAdminTest {

    private static final PasswordHash PASSWORD = PasswordHash.of("correct password".toCharArray());

    private final Database database = TestDatabase.migrated();
    private final MonitorRepository monitors = new MonitorRepository();
    private final Browser browser = new Browser(Website.create(
            new AdminRoutes(new AdminConfig(PASSWORD, true), Clock.systemUTC(), new JdbcMonitorService(database),
                    new FailureQuery(database), TargetPolicy.ALLOW_ALL)));

    @BeforeEach
    void logIn() {
        browser.post("/login", Map.of("password", "correct password"));
    }

    @AfterEach
    void closeDatabase() {
        database.close();
    }

    @Test
    void createsAndEditsAMonitor() {
        browser.get("/admin/monitors/new");

        Response created = browser.post("/admin/monitors", fields("Example", "https://example.com", "60"));

        assertEquals(303, created.status());
        assertEquals("/admin", created.headers().get("Location"));
        Monitor monitor = all().getFirst();
        assertEquals(URI.create("https://example.com"), monitor.url());

        assertTrue(Browser.text(browser.get("/admin/monitors/" + monitor.id() + "/edit")).contains("value=\"Example\""));
        assertEquals(303, browser.post("/admin/monitors/" + monitor.id(),
                fields("Renamed", "https://example.com", "120")).status());
        assertEquals("Renamed", all().getFirst().name());
        assertEquals(Duration.ofSeconds(120), all().getFirst().interval());
    }

    @Test
    void rejectsAnAddressInAPrivateNetwork() {
        Browser guarded = new Browser(Website.create(new AdminRoutes(new AdminConfig(PASSWORD, true),
                Clock.systemUTC(), new JdbcMonitorService(database), new FailureQuery(database), new PublicOnlyPolicy(InetAddress::getAllByName))));
        guarded.post("/login", Map.of("password", "correct password"));
        guarded.get("/admin/monitors/new");

        Response response = guarded.post("/admin/monitors",
                fields("Metadata", "http://169.254.169.254/latest", "60"));

        assertEquals(422, response.status());
        assertTrue(Browser.text(response).contains("private network"));
        assertEquals(List.of(), all());
    }

    @Test
    void keepsTheValuesAfterAMistake() {
        browser.get("/admin/monitors/new");

        Response response = browser.post("/admin/monitors", fields("\"><script>", "not an address", "60"));

        assertEquals(422, response.status());
        String page = Browser.text(response);
        assertTrue(page.contains("value=\"&quot;&gt;&lt;script&gt;\""));
        assertTrue(page.contains("value=\"not an address\""));
        assertTrue(page.contains("id=\"url-error\""));
        assertEquals(List.of(), all());
    }

    @Test
    void pausesResumesAndDeletesAMonitor() {
        browser.get("/admin/monitors/new");
        browser.post("/admin/monitors", fields("Example", "https://example.com", "60"));
        String path = "/admin/monitors/" + all().getFirst().id();

        assertEquals(303, browser.post(path + "/pause", Map.of()).status());
        assertTrue(Browser.text(browser.get("/admin")).contains("Paused."));
        assertEquals(303, browser.post(path + "/resume", Map.of()).status());
        assertTrue(!Browser.text(browser.get("/admin")).contains("Paused."));

        assertTrue(Browser.text(browser.get(path + "/delete")).contains("cannot be undone"));
        assertEquals(1, all().size());
        assertEquals(403, browser.post(path + "/delete", Map.of("csrf_token", "guess")).status());
        assertEquals(303, browser.post(path + "/delete", Map.of()).status());
        assertEquals(List.of(), all());
        assertEquals(404, browser.post(path + "/pause", Map.of()).status());
    }

    @Test
    void rejectsAFormWithoutTheCorrectToken() {
        browser.get("/admin/monitors/new");
        Map<String, String> forged = new HashMap<>(fields("Example", "https://example.com", "60"));
        forged.put("csrf_token", "guess");

        assertEquals(403, browser.post("/admin/monitors", forged).status());
        assertEquals(List.of(), all());
    }

    @Test
    void answers404ForAMissingMonitor() {
        assertEquals(404, browser.get("/admin/monitors/999/edit").status());
        browser.get("/admin/monitors/new");
        assertEquals(404,
                browser.post("/admin/monitors/999", fields("Example", "https://example.com", "60")).status());
    }

    private static Map<String, String> fields(String name, String url, String interval) {
        return Map.of("name", name, "url", url, "interval", interval, "timeout", "10", "failure_threshold", "2");
    }

    private List<Monitor> all() {
        return database.withConnection(monitors::findAll);
    }
}
