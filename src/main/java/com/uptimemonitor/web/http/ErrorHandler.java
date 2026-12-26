package com.uptimemonitor.web.http;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.util.function.IntFunction;

/** Turns exceptions into error pages. Details of unexpected errors go only to the log. */
public final class ErrorHandler implements Handler {

    private static final Logger LOG = System.getLogger(ErrorHandler.class.getName());

    private final Handler next;
    private final IntFunction<String> errorPage;

    /** @param errorPage creates the HTML for an error status */
    public ErrorHandler(Handler next, IntFunction<String> errorPage) {
        this.next = next;
        this.errorPage = errorPage;
    }

    @Override
    public Response handle(Request request) {
        try {
            return next.handle(request);
        } catch (HttpException e) {
            Response response = Response.html(e.status(), errorPage.apply(e.status()));
            return e.allow().isEmpty() ? response : response.withHeader("Allow", e.allow());
        } catch (RuntimeException e) {
            LOG.log(Level.ERROR, "Request failed: " + request.method() + " /" + String.join("/", request.path()), e);
            return Response.html(500, errorPage.apply(500));
        }
    }
}
