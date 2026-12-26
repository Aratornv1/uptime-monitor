package com.uptimemonitor.web;

import com.uptimemonitor.web.html.Page;

/** Explains an error to the visitor without technical details. */
final class ErrorPage {

    private ErrorPage() {
    }

    static String render(int status) {
        String title = switch (status) {
            case 403 -> "You cannot do this";
            case 404 -> "Page not found";
            case 405 -> "This action is not available here";
            case 500 -> "Something went wrong";
            default -> "The request could not be processed";
        };
        String advice = switch (status) {
            case 403 -> "Your session may have ended. Log in and try again.";
            case 404 -> "The address may be wrong, or the monitor was deleted.";
            case 500 -> "The problem was written to the log. Try again in a minute.";
            default -> "Go back and try again.";
        };
        return Page.forVisitors(title, """
                <h1>%s</h1>
                <p>%s</p>
                <p><a href="/">Go to the status page</a></p>
                """.formatted(title, advice));
    }
}
