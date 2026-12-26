package com.uptimemonitor.check;

import com.uptimemonitor.monitor.Monitor;
import java.io.IOException;
import java.io.InputStream;
import java.net.ConnectException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.net.http.HttpTimeoutException;
import java.nio.channels.UnresolvedAddressException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.net.ssl.SSLException;

/** Checks a site with a single GET request. */
public final class HttpChecker implements Checker, AutoCloseable {

    private static final String USER_AGENT = "UptimeMonitor/0.1";

    // Without its own executor, the client keeps a pool of platform threads, one per running request.
    private final ExecutorService threads = Executors.newVirtualThreadPerTaskExecutor();
    private final HttpClient client;
    private final Clock clock;

    public HttpChecker(Clock clock) {
        this.clock = clock;
        this.client = HttpClient.newBuilder()
                .executor(threads)
                .version(HttpClient.Version.HTTP_1_1)
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    @Override
    public CheckResult check(Monitor monitor) throws InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(monitor.url())
                .timeout(monitor.timeout())
                .header("User-Agent", USER_AGENT)
                .GET()
                .build();

        Instant checkedAt = clock.instant();
        long start = System.nanoTime();
        try {
            // The request timeout covers only the headers. This handler returns as soon as they
            // arrive, so a slow body cannot block the check.
            HttpResponse<InputStream> response = client.send(request, BodyHandlers.ofInputStream());
            Duration responseTime = Duration.ofNanos(System.nanoTime() - start);
            discardBody(response);
            return CheckResult.answered(checkedAt, response.statusCode(), responseTime);
        } catch (IOException e) {
            return CheckResult.failed(checkedAt, toError(e));
        }
    }

    @Override
    public void close() {
        client.shutdownNow();
        threads.shutdownNow();
    }

    /** Closes the body without reading it, which also closes the connection. */
    private static void discardBody(HttpResponse<InputStream> response) {
        try {
            response.body().close();
        } catch (IOException e) {
            // The headers have already arrived, so the check itself is complete.
        }
    }

    private static CheckError toError(IOException e) {
        return switch (e) {
            case HttpTimeoutException _ -> CheckError.TIMEOUT;
            case SSLException _ -> CheckError.TLS_ERROR;
            case ConnectException _ when hasCause(e, UnresolvedAddressException.class) -> CheckError.DNS_ERROR;
            case ConnectException _ -> CheckError.CONNECTION_REFUSED;
            default -> CheckError.CONNECTION_ERROR;
        };
    }

    private static boolean hasCause(Throwable error, Class<? extends Throwable> type) {
        for (Throwable cause = error.getCause(); cause != null; cause = cause.getCause()) {
            if (type.isInstance(cause)) {
                return true;
            }
        }
        return false;
    }
}
