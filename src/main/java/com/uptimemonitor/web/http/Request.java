package com.uptimemonitor.web.http;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * One HTTP request. The path is split into decoded parts: {@code /monitors/7} is {@code [monitors, 7]}.
 * Names of headers are in lower case.
 */
public record Request(
        String method, List<String> path, Map<String, String> headers, Map<String, String> pathParameters,
        byte[] body, String clientAddress) {

    Request withPathParameters(Map<String, String> parameters) {
        return new Request(method, path, headers, parameters, body, clientAddress);
    }

    Request withClientAddress(String address) {
        return new Request(method, path, headers, pathParameters, body, address);
    }

    /** @param name the name in lower case */
    public Optional<String> header(String name) {
        return Optional.ofNullable(headers.get(name));
    }

    public String pathParameter(String name) {
        String value = pathParameters.get(name);
        if (value == null) {
            throw new IllegalArgumentException("The route has no parameter named " + name);
        }
        return value;
    }

    /** @throws HttpException if the body is not a form */
    public FormData form() {
        if (!header("content-type").orElse("").startsWith(FormData.CONTENT_TYPE)) {
            throw HttpException.badRequest();
        }
        return FormData.parse(body);
    }

    /** Reads a numeric ID from the path. Text that is not an ID cannot match anything, so it means 404. */
    public long idParameter(String name) {
        try {
            return Long.parseLong(pathParameter(name));
        } catch (NumberFormatException e) {
            throw HttpException.notFound();
        }
    }
}
