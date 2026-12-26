package com.uptimemonitor.web.http;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BehindProxyTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "203.0.113.7           | 203.0.113.7",
        "1.2.3.4, 203.0.113.7  | 203.0.113.7",
        "''                    | 172.18.0.2"
    })
    void usesTheAddressThatTheProxyAdded(String header, String expected) {
        Handler handler = new BehindProxy(request -> Response.text(200, request.clientAddress()));
        Map<String, String> headers = header.isEmpty() ? Map.of() : Map.of("x-forwarded-for", header);

        Response response = handler.handle(
                new Request("GET", List.of(""), headers, Map.of(), new byte[0], "172.18.0.2"));

        assertEquals(expected, new String(response.body(), StandardCharsets.UTF_8));
    }
}
