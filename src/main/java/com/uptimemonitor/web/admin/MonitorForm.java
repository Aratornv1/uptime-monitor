package com.uptimemonitor.web.admin;

import com.uptimemonitor.monitor.Monitor;
import com.uptimemonitor.web.http.FormData;

/** The values of the monitor form, exactly as they were typed. */
record MonitorForm(String name, String url, String interval, String timeout, String failureThreshold) {

    static final String NAME = "name";
    static final String URL = "url";
    static final String INTERVAL = "interval";
    static final String TIMEOUT = "timeout";
    static final String THRESHOLD = "failure_threshold";

    /** The values of a new monitor. */
    static MonitorForm empty() {
        return new MonitorForm("", "",
                Long.toString(Monitor.DEFAULT_INTERVAL.toSeconds()),
                Long.toString(Monitor.DEFAULT_TIMEOUT.toSeconds()),
                Integer.toString(Monitor.DEFAULT_FAILURE_THRESHOLD));
    }

    static MonitorForm of(FormData data) {
        return new MonitorForm(data.get(NAME).strip(), data.get(URL).strip(), data.get(INTERVAL).strip(),
                data.get(TIMEOUT).strip(), data.get(THRESHOLD).strip());
    }

    static MonitorForm of(Monitor monitor) {
        return new MonitorForm(monitor.name(), monitor.url().toString(),
                Long.toString(monitor.interval().toSeconds()),
                Long.toString(monitor.timeout().toSeconds()),
                Integer.toString(monitor.failureThreshold()));
    }
}
