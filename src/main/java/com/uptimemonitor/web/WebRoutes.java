package com.uptimemonitor.web;

import com.uptimemonitor.web.http.ErrorHandler;
import com.uptimemonitor.web.http.Handler;
import com.uptimemonitor.web.http.Router;
import com.uptimemonitor.web.http.SecurityHeaders;

/** Lists all addresses of the service. They are described in docs/routes.md. */
public final class WebRoutes {

    private WebRoutes() {
    }

    public static Handler create() {
        Router router = new Router()
                .get("/static/{file}", new StaticFiles());
        return new SecurityHeaders(new ErrorHandler(router, ErrorPage::render));
    }
}
