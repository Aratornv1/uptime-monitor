package com.uptimemonitor.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.uptimemonitor.check.DailyStatsRepository;
import com.uptimemonitor.check.ResponseTimes;
import com.uptimemonitor.db.Database;
import com.uptimemonitor.db.TestDatabase;
import com.uptimemonitor.incident.IncidentRepository;
import com.uptimemonitor.status.DetailsQuery;
import com.uptimemonitor.status.StatusQuery;
import com.uptimemonitor.web.http.ErrorHandler;
import com.uptimemonitor.web.http.Request;
import com.uptimemonitor.web.http.Response;
import com.uptimemonitor.web.http.Router;
import com.uptimemonitor.web.http.WebServer;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class WebServerTest {

    private final Database database = TestDatabase.migrated();
    private final WebServer server = WebServer.start("127.0.0.1", 0,
            Website.create(new PublicRoutes(new StatusQuery(database, new DailyStatsRepository()),
                    new DetailsQuery(database, new ResponseTimes(), new IncidentRepository()), Clock.systemUTC())));
    private final HttpClient client = HttpClient.newHttpClient();

    @AfterEach
    void stop() {
        client.close();
        server.close();
        database.close();
    }

    @Test
    void showsTheStatusPage() throws Exception {
        HttpResponse<String> response = send("GET", "/");

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("No sites are monitored yet"));
    }

    @Test
    void reportsHealthOnlyWhileTheDatabaseAnswers() {
        assertEquals(200, health(database::isAvailable).status());
        assertEquals(503, health(() -> false).status());
    }

    @Test
    void servesStaticFiles() throws Exception {
        HttpResponse<String> response = send("GET", "/static/base.css");

        assertEquals(200, response.statusCode());
        assertEquals("text/css; charset=utf-8", response.headers().firstValue("Content-Type").orElseThrow());
        assertTrue(response.body().contains(":root"));
    }

    @Test
    void doesNotSendAnUnchangedFileAgain() throws Exception {
        URI uri = URI.create("http://127.0.0.1:" + server.port() + "/static/base.css");
        String tag = send("GET", "/static/base.css").headers().firstValue("ETag").orElseThrow();

        HttpResponse<String> response = client.send(
                HttpRequest.newBuilder(uri).header("If-None-Match", tag).build(), BodyHandlers.ofString());

        assertEquals(304, response.statusCode());
        assertEquals("", response.body());
    }

    @Test
    void answersHeadWithoutABody() throws Exception {
        HttpResponse<String> response = send("HEAD", "/static/base.css");

        assertEquals(200, response.statusCode());
        assertEquals("", response.body());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "/unknown", "/static/", "/static/unknown.css", "/static/..%2Fdb%2Fmigration%2F001_create_monitors.sql",
        "/static/../db/migration/001_create_monitors.sql"
    })
    void answers404WithAPage(String path) throws Exception {
        HttpResponse<String> response = send("GET", path);

        assertEquals(404, response.statusCode());
        assertTrue(response.body().contains("Page not found"));
    }

    @Test
    void answers405WithTheAllowHeader() throws Exception {
        HttpResponse<String> response = send("POST", "/static/base.css");

        assertEquals(405, response.statusCode());
        assertEquals("GET", response.headers().firstValue("Allow").orElseThrow());
    }

    @Test
    void addsSecurityHeadersToEveryResponse() throws Exception {
        for (String path : new String[] {"/static/base.css", "/unknown"}) {
            HttpResponse<String> response = send("GET", path);

            assertTrue(response.headers().firstValue("Content-Security-Policy").orElse("").contains("default-src 'none'"));
            assertEquals("nosniff", response.headers().firstValue("X-Content-Type-Options").orElse(""));
        }
    }

    @Test
    void rejectsALargeBody() throws Exception {
        URI uri = URI.create("http://127.0.0.1:" + server.port() + "/");
        HttpRequest request = HttpRequest.newBuilder(uri).POST(BodyPublishers.ofByteArray(new byte[16 * 1024 + 1])).build();

        assertEquals(413, client.send(request, BodyHandlers.ofString()).statusCode());
    }

    @Test
    void hidesDetailsOfUnexpectedErrors() throws Exception {
        Router broken = new Router().get("/", _ -> {
            throw new IllegalStateException("Expected by the test: secret");
        });
        try (WebServer brokenServer = WebServer.start("127.0.0.1", 0, new ErrorHandler(broken, ErrorPage::render))) {
            HttpResponse<String> response = send(brokenServer, "GET", "/");

            assertEquals(500, response.statusCode());
            assertFalse(response.body().contains("secret"));
        }
    }

    private static Response health(BooleanSupplier healthy) {
        return Website.create(new HealthRoutes(healthy))
                .handle(new Request("GET", List.of("healthz"), Map.of(), Map.of(), new byte[0], "127.0.0.1"));
    }

    private HttpResponse<String> send(String method, String path) throws IOException, InterruptedException {
        return send(server, method, path);
    }

    private HttpResponse<String> send(WebServer target, String method, String path)
            throws IOException, InterruptedException {
        URI uri = URI.create("http://127.0.0.1:" + target.port() + path);
        return client.send(HttpRequest.newBuilder(uri).method(method, BodyPublishers.noBody()).build(),
                BodyHandlers.ofString());
    }
}
