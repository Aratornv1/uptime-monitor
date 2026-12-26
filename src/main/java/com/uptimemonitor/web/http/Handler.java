package com.uptimemonitor.web.http;

/** Answers a request. */
@FunctionalInterface
public interface Handler {

    /** @throws HttpException to answer with an error page */
    Response handle(Request request);
}
