package com.uptimemonitor.web.http;

/** A group of related addresses. */
@FunctionalInterface
public interface Routes {

    void addTo(Router router);
}
