package com.uptimemonitor.web.admin;

import com.uptimemonitor.auth.Session;
import com.uptimemonitor.web.http.Request;
import com.uptimemonitor.web.http.Response;

/** Answers a request of the logged-in admin. */
@FunctionalInterface
interface AdminHandler {

    Response handle(Request request, Session session);
}
