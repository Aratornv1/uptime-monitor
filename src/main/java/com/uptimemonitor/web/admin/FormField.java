package com.uptimemonitor.web.admin;

import com.uptimemonitor.web.html.Html;

/**
 * One labelled input with its hint and error message.
 *
 * @param attributes constant HTML attributes such as the type and limits
 * @param hint a constant explanation, or an empty string
 * @param error why the value was rejected, or an empty string
 */
record FormField(String name, String label, String value, String attributes, String hint, String error) {

    String render() {
        String describedBy = "";
        String messages = "";
        if (!hint.isEmpty()) {
            describedBy = name + "-hint";
            messages = "<p class=\"hint\" id=\"" + name + "-hint\">" + hint + "</p>";
        }
        if (!error.isEmpty()) {
            describedBy = (describedBy + " " + name + "-error").strip();
            messages += "<p class=\"field-error\" id=\"" + name + "-error\">" + Html.escape(error) + "</p>";
        }
        String state = (describedBy.isEmpty() ? "" : " aria-describedby=\"" + describedBy + "\"")
                + (error.isEmpty() ? "" : " aria-invalid=\"true\"");
        return """
                <div class="field">
                <label for="%1$s">%2$s</label>
                <input id="%1$s" name="%1$s" value="%3$s" %4$s required%5$s>
                %6$s
                </div>""".formatted(name, label, Html.escape(value), attributes, state, messages);
    }
}
