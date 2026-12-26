package com.uptimemonitor.check;

/** Describes why a check failed, with the HTTP status if the site answered. */
public final class FailureText {

    private FailureText() {
    }

    public static String of(CheckResult failed) {
        CheckError error = failed.error().orElseThrow();
        if (error != CheckError.HTTP_STATUS) {
            return error.description();
        }
        int code = failed.statusCode().orElseThrow();
        String name = name(code);
        return "HTTP " + code + (name.isEmpty() ? "" : " " + name);
    }

    private static String name(int code) {
        return switch (code) {
            case 400 -> "Bad Request";
            case 401 -> "Unauthorized";
            case 403 -> "Forbidden";
            case 404 -> "Not Found";
            case 405 -> "Method Not Allowed";
            case 408 -> "Request Timeout";
            case 429 -> "Too Many Requests";
            case 500 -> "Internal Server Error";
            case 501 -> "Not Implemented";
            case 502 -> "Bad Gateway";
            case 503 -> "Service Unavailable";
            case 504 -> "Gateway Timeout";
            default -> "";
        };
    }
}
