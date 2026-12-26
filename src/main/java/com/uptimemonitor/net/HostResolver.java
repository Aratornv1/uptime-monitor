package com.uptimemonitor.net;

import java.net.InetAddress;
import java.net.UnknownHostException;

/** Finds the addresses of a host. Tests replace it, so they do not depend on real DNS. */
@FunctionalInterface
public interface HostResolver {

    InetAddress[] resolve(String host) throws UnknownHostException;
}
