package com.uptimemonitor.web.html;

/**
 * The frame that all pages share.
 *
 * @param title plain text; it is escaped here
 * @param stylesheet the name of the additional style file
 * @param navigation the HTML in the header, or an empty string
 * @param main the HTML of the main part; its values must already be escaped
 */
public record Page(String title, String stylesheet, String navigation, String main) {

    /** Creates a page for visitors. */
    public static String forVisitors(String title, String main) {
        return new Page(title, "status.css", "", main).render();
    }

    public String render() {
        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                <meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1">
                <title>%s</title>
                <link rel="icon" href="/static/favicon.svg" type="image/svg+xml">
                <link rel="stylesheet" href="/static/base.css">
                <link rel="stylesheet" href="/static/%s">
                </head>
                <body>
                <a class="skip-link" href="#main">Skip to content</a>
                <header class="site-header"><a class="wordmark" href="/">Uptime Monitor</a>%s</header>
                <main id="main">
                %s
                </main>
                </body>
                </html>
                """.formatted(Html.escape(title), stylesheet, navigation, main);
    }
}
