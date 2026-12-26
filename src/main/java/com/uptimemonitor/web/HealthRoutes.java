package com.uptimemonitor.web;

import com.uptimemonitor.web.http.Response;
import com.uptimemonitor.web.http.Router;
import com.uptimemonitor.web.http.Routes;
import java.util.function.BooleanSupplier;

/** Tells Docker and external monitors whether the service can work. */
public final class HealthRoutes implements Routes {

    private final BooleanSupplier healthy;

    public HealthRoutes(BooleanSupplier healthy) {
        this.healthy = healthy;
    }

    @Override
    public void addTo(Router router) {
        router.get("/healthz", _ -> (healthy.getAsBoolean()
                ? Response.text(200, "ok")
                : Response.text(503, "database unavailable"))
                .withHeader("Cache-Control", "no-store"));
    }
}
