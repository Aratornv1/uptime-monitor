package com.uptimemonitor.web;

import com.uptimemonitor.status.StatusQuery;
import com.uptimemonitor.web.http.ErrorHandler;
import com.uptimemonitor.web.http.Handler;
import com.uptimemonitor.web.http.Router;
import com.uptimemonitor.web.http.SecurityHeaders;
import com.uptimemonitor.web.status.StatusPageHandler;
import java.time.Clock;

/** Lists all addresses of the service. They are described in docs/routes.md. */
public final class WebRoutes {

    private WebRoutes() {
    }

    public static Handler create(StatusQuery statusQuery) {
        Router router = new Router()
                .get("/", new StatusPageHandler(statusQuery, Clock.systemUTC()))
                .get("/static/{file}", new StaticFiles());
        return new SecurityHeaders(new ErrorHandler(router, ErrorPage::render));
    }
}
