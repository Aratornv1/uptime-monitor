package com.uptimemonitor.web.admin;

import com.uptimemonitor.auth.Session;
import com.uptimemonitor.status.FailureQuery;
import com.uptimemonitor.web.http.Request;
import com.uptimemonitor.web.http.Response;

/** Shows the requests that failed. */
final class FailureController {

    private static final int LIMIT = 100;

    private final FailureQuery query;

    FailureController(FailureQuery query) {
        this.query = query;
    }

    Response list(Request request, Session session) {
        return Response.html(200, FailureListPage.render(query.findLatest(LIMIT), session));
    }
}
