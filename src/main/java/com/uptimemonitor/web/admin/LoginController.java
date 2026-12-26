package com.uptimemonitor.web.admin;

import com.uptimemonitor.auth.Authenticator;
import com.uptimemonitor.auth.Authenticator.Result;
import com.uptimemonitor.auth.LoginLimiter;
import com.uptimemonitor.auth.Session;
import com.uptimemonitor.auth.SessionStore;
import com.uptimemonitor.web.http.Request;
import com.uptimemonitor.web.http.Response;

/** Handles login and logout. */
final class LoginController {

    private final Authenticator authenticator;
    private final SessionStore sessions;
    private final SessionCookie cookie;

    LoginController(Authenticator authenticator, SessionStore sessions, SessionCookie cookie) {
        this.authenticator = authenticator;
        this.sessions = sessions;
        this.cookie = cookie;
    }

    Response showForm(Request request) {
        return Response.html(200, LoginPage.render(""));
    }

    Response logIn(Request request) {
        return switch (authenticator.logIn(request.clientAddress(), request.form().get("password"))) {
            case Result.Success(Session session) ->
                    Response.redirect("/admin").withHeader("Set-Cookie", cookie.create(session));
            case Result.WrongPassword() -> Response.html(422, LoginPage.render("The password is wrong."));
            case Result.TooManyAttempts() -> Response.html(429, LoginPage.render("Too many attempts. Try again in "
                    + LoginLimiter.WINDOW.toMinutes() + " minutes."))
                    .withHeader("Retry-After", Long.toString(LoginLimiter.WINDOW.toSeconds()));
        };
    }

    Response logOut(Request request, Session session) {
        sessions.delete(session);
        return Response.redirect("/").withHeader("Set-Cookie", cookie.delete());
    }
}
