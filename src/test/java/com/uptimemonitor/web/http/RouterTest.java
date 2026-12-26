package com.uptimemonitor.web.http;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class RouterTest {

    private final Router router = new Router()
            .get("/", _ -> Response.text(200, "home"))
            .get("/monitors/{id}", request -> Response.text(200, "monitor " + request.pathParameter("id")))
            .post("/monitors/{id}", _ -> Response.text(200, "saved"))
            .get("/ids/{id}", request -> Response.text(200, "id " + request.idParameter("id")));

    @ParameterizedTest
    @CsvSource({
        "GET,  /,               home",
        "HEAD, /,               home",
        "GET,  /monitors/7,     monitor 7",
        "POST, /monitors/7,     saved",
        "GET,  /monitors/a%2Fb, monitor a/b",
        "GET,  /monitors/a+b,   monitor a+b",
        "GET,  /ids/42,         id 42"
    })
    void findsTheHandler(String method, String path, String expected) {
        assertEquals(expected, new String(send(method, path).body(), StandardCharsets.UTF_8));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/unknown", "/monitors", "/monitors/7/", "/monitors/7/edit", "//", "/ids/abc"})
    void answers404ForUnknownPaths(String path) {
        assertEquals(404, assertThrows(HttpException.class, () -> send("GET", path)).status());
    }

    @Test
    void answers405WithTheAllowedMethods() {
        HttpException error = assertThrows(HttpException.class, () -> send("DELETE", "/monitors/7"));

        assertEquals(405, error.status());
        assertEquals("GET, POST", error.allow());
    }

    @Test
    void answers400ForABrokenPath() {
        assertEquals(400, assertThrows(HttpException.class, () -> send("GET", "/monitors/%zz")).status());
    }

    private Response send(String method, String path) {
        return router.handle(new Request(method, Paths.split(path), Map.of(), Map.of(), new byte[0], "127.0.0.1"));
    }
}
