package com.uptimemonitor.web.http;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Sends each request to the handler that matches its method and full path. */
public final class Router implements Handler {

    private record Route(String method, PathPattern pattern, Handler handler) {
    }

    private final List<Route> routes = new ArrayList<>();

    public Router get(String pattern, Handler handler) {
        return add("GET", pattern, handler);
    }

    public Router post(String pattern, Handler handler) {
        return add("POST", pattern, handler);
    }

    private Router add(String method, String pattern, Handler handler) {
        routes.add(new Route(method, PathPattern.parse(pattern), handler));
        return this;
    }

    @Override
    public Response handle(Request request) {
        // A HEAD request gets the same headers as GET. The server leaves out the body.
        String method = request.method().equals("HEAD") ? "GET" : request.method();
        Set<String> allowed = new HashSet<>();
        for (Route route : routes) {
            Optional<Map<String, String>> parameters = route.pattern().match(request.path());
            if (parameters.isPresent()) {
                if (route.method().equals(method)) {
                    return route.handler().handle(request.withPathParameters(parameters.get()));
                }
                allowed.add(route.method());
            }
        }
        throw allowed.isEmpty() ? HttpException.notFound() : HttpException.methodNotAllowed(allowed);
    }
}
