package com.uptimemonitor.web.status;

import com.uptimemonitor.status.StatusQuery;
import com.uptimemonitor.web.http.Handler;
import com.uptimemonitor.web.http.Request;
import com.uptimemonitor.web.http.Response;
import java.time.Clock;
import java.time.LocalDate;

/** Answers with the public status page. */
public final class StatusPageHandler implements Handler {

    private static final int DAYS = 30;

    private final StatusQuery query;
    private final Clock clock;

    /** @param clock must use UTC, because days are counted in UTC */
    public StatusPageHandler(StatusQuery query, Clock clock) {
        this.query = query;
        this.clock = clock;
    }

    @Override
    public Response handle(Request request) {
        LocalDate today = LocalDate.now(clock);
        LocalDate firstDay = today.minusDays(DAYS - 1L);
        return Response.html(200, StatusPage.render(query.findAll(firstDay), firstDay, today));
    }
}
