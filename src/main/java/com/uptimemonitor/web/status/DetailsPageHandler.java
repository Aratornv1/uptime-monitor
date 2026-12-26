package com.uptimemonitor.web.status;

import com.uptimemonitor.status.DetailsQuery;
import com.uptimemonitor.web.http.Handler;
import com.uptimemonitor.web.http.HttpException;
import com.uptimemonitor.web.http.Request;
import com.uptimemonitor.web.http.Response;
import java.time.Clock;

/** Answers with the page of one monitor. */
public final class DetailsPageHandler implements Handler {

    private final DetailsQuery query;
    private final Clock clock;

    public DetailsPageHandler(DetailsQuery query, Clock clock) {
        this.query = query;
        this.clock = clock;
    }

    @Override
    public Response handle(Request request) {
        return query.find(request.idParameter("id"), clock.instant())
                .map(details -> Response.html(200, DetailsPage.render(details)))
                .orElseThrow(HttpException::notFound);
    }
}
