package com.uptimemonitor.status;

import com.uptimemonitor.check.CheckResult;
import java.net.URI;
import java.time.Duration;

/**
 * One request that failed.
 *
 * @param startedOutage true if an incident began with this request
 */
public record FailedCheck(String monitorName, URI url, Duration timeout, CheckResult result, boolean startedOutage) {
}
