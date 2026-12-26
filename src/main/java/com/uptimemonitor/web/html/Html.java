package com.uptimemonitor.web.html;

/** Makes text safe for HTML. */
public final class Html {

    private Html() {
    }

    /** Escapes text for an element or a quoted attribute. Use it for every value that is not a constant. */
    public static String escape(String text) {
        StringBuilder result = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '&' -> result.append("&amp;");
                case '<' -> result.append("&lt;");
                case '>' -> result.append("&gt;");
                case '"' -> result.append("&quot;");
                case '\'' -> result.append("&#39;");
                default -> result.append(c);
            }
        }
        return result.toString();
    }
}
