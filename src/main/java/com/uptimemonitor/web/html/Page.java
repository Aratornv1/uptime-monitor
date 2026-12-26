package com.uptimemonitor.web.html;

/** The frame that all pages share. */
public final class Page {

    private Page() {
    }

    /**
     * Creates a complete page.
     *
     * @param title plain text; it is escaped here
     * @param main the HTML of the main part; its values must already be escaped
     */
    public static String render(String title, String main) {
        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                <meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1">
                <title>%s</title>
                <link rel="icon" href="/static/favicon.svg" type="image/svg+xml">
                <link rel="stylesheet" href="/static/base.css">
                <link rel="stylesheet" href="/static/status.css">
                </head>
                <body>
                <a class="skip-link" href="#main">Skip to content</a>
                <header class="site-header"><a class="wordmark" href="/">Uptime Monitor</a></header>
                <main id="main">
                %s
                </main>
                </body>
                </html>
                """.formatted(Html.escape(title), main);
    }
}
