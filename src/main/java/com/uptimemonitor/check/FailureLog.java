package com.uptimemonitor.check;

import com.uptimemonitor.monitor.Monitor;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.net.URI;

/** Writes every failed check to the log, then passes the result on. */
public final class FailureLog implements ResultListener {

    private static final Logger LOG = System.getLogger(FailureLog.class.getName());

    private final ResultListener next;

    public FailureLog(ResultListener next) {
        this.next = next;
    }

    @Override
    public void onResult(Monitor monitor, CheckResult result) {
        if (!result.success()) {
            LOG.log(Level.WARNING, line(monitor, result));
        }
        next.onResult(monitor, result);
    }

    static String line(Monitor monitor, CheckResult failed) {
        String time = failed.responseTime()
                .map(response -> " after " + response.toMillis() + " ms")
                .orElse("");
        return "Check failed: monitor " + monitor.id() + " GET " + withoutSecrets(monitor.url())
                + " -> " + FailureText.of(failed) + time;
    }

    /** A password or a token in the address must not reach the log. */
    private static String withoutSecrets(URI url) {
        String port = url.getPort() == -1 ? "" : ":" + url.getPort();
        return url.getScheme() + "://" + url.getHost() + port + url.getRawPath();
    }
}
