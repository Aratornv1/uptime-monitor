package com.uptimemonitor.web.admin;

import com.uptimemonitor.auth.Session;
import com.uptimemonitor.auth.SessionStore;
import com.uptimemonitor.web.http.Handler;
import com.uptimemonitor.web.http.HttpException;
import com.uptimemonitor.web.http.Request;
import com.uptimemonitor.web.http.Response;
import java.util.Optional;

/** Lets only the logged-in admin through, and only with forms that this service created. */
final class AdminGuard {

    static final String CSRF_FIELD = "csrf_token";

    private final SessionStore sessions;
    private final SessionCookie cookie;

    AdminGuard(SessionStore sessions, SessionCookie cookie) {
        this.sessions = sessions;
        this.cookie = cookie;
    }

    Handler protect(AdminHandler handler) {
        return request -> {
            boolean changesData = request.method().equals("POST");
            Optional<Session> session = cookie.readId(request).flatMap(sessions::find);
            if (session.isEmpty()) {
                if (changesData) {
                    throw HttpException.forbidden();
                }
                return Response.redirect("/login");
            }
            if (changesData && !session.get().hasCsrfToken(request.form().get(CSRF_FIELD))) {
                throw HttpException.forbidden();
            }
            return withoutCache(handler.handle(request, session.get()));
        };
    }

    /** Admin pages must not stay in the browser after logout. */
    private static Response withoutCache(Response response) {
        return response.withHeader("Cache-Control", "no-store");
    }
}
