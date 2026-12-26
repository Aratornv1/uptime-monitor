package com.uptimemonitor.web;

import com.uptimemonitor.status.DetailsQuery;
import com.uptimemonitor.status.StatusQuery;
import com.uptimemonitor.web.http.Router;
import com.uptimemonitor.web.http.Routes;
import com.uptimemonitor.web.status.DetailsPageHandler;
import com.uptimemonitor.web.status.StatusPageHandler;
import java.time.Clock;

/** The addresses that everybody can open. */
public final class PublicRoutes implements Routes {

    private final StatusQuery statusQuery;
    private final DetailsQuery detailsQuery;
    private final Clock clock;

    public PublicRoutes(StatusQuery statusQuery, DetailsQuery detailsQuery, Clock clock) {
        this.statusQuery = statusQuery;
        this.detailsQuery = detailsQuery;
        this.clock = clock;
    }

    @Override
    public void addTo(Router router) {
        router.get("/", new StatusPageHandler(statusQuery, clock))
                .get("/monitors/{id}", new DetailsPageHandler(detailsQuery, clock))
                .get("/static/{file}", new StaticFiles());
    }
}
