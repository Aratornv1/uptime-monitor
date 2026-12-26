package com.uptimemonitor.web.http;

import java.util.List;
import java.util.Map;

/** One HTTP request. The path is split into decoded parts: {@code /monitors/7} is {@code [monitors, 7]}. */
public record Request(String method, List<String> path, Map<String, String> pathParameters) {

    Request withPathParameters(Map<String, String> parameters) {
        return new Request(method, path, parameters);
    }

    public String pathParameter(String name) {
        String value = pathParameters.get(name);
        if (value == null) {
            throw new IllegalArgumentException("The route has no parameter named " + name);
        }
        return value;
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
