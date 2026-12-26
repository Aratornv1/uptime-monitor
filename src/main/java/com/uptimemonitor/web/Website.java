package com.uptimemonitor.web;

import com.uptimemonitor.web.http.ErrorHandler;
import com.uptimemonitor.web.http.Handler;
import com.uptimemonitor.web.http.Router;
import com.uptimemonitor.web.http.Routes;
import com.uptimemonitor.web.http.SecurityHeaders;

/** Combines all routes with error pages and security headers. The addresses are described in docs/routes.md. */
public final class Website {

    private Website() {
    }

    public static Handler create(Routes... groups) {
        Router router = new Router();
        for (Routes group : groups) {
            group.addTo(router);
        }
        return new SecurityHeaders(new ErrorHandler(router, ErrorPage::render));
    }
}
