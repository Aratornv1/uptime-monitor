package com.uptimemonitor.web.admin;

import com.uptimemonitor.web.html.Html;
import com.uptimemonitor.web.html.Page;

/** Creates the HTML of the login page. */
final class LoginPage {

    private LoginPage() {
    }

    /** @param error explains why the last attempt failed, or an empty string */
    static String render(String error) {
        String message = error.isEmpty() ? "" : "<p class=\"field-error\" id=\"password-error\" role=\"alert\">"
                + Html.escape(error) + "</p>";
        String state = error.isEmpty() ? "" : " aria-invalid=\"true\" aria-describedby=\"password-error\"";
        return new Page("Log in", "admin.css", "", """
                <h1>Log in</h1>
                <form class="form" method="post" action="/login">
                <div class="field">
                <label for="password">Admin password</label>
                <input id="password" name="password" type="password" autocomplete="current-password" required autofocus%s>
                %s
                </div>
                <button class="button" type="submit">Log in</button>
                </form>
                """.formatted(state, message)).render();
    }
}
