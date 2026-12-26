package com.uptimemonitor;

/** Starts the service. */
public final class App {

    private App() {
    }

    static String startMessage() {
        return "Uptime Monitor is starting on Java " + Runtime.version().feature();
    }

    public static void main(String[] args) {
        System.out.println(startMessage());
    }
}
