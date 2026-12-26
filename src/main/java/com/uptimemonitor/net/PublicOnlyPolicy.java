package com.uptimemonitor.net;

import java.net.UnknownHostException;
import java.util.stream.Stream;

/**
 * Allows only hosts on the public internet, so the service cannot be used to reach its own server or
 * network. All addresses of a name must be public.
 */
public final class PublicOnlyPolicy implements TargetPolicy {

    private final HostResolver resolver;

    public PublicOnlyPolicy(HostResolver resolver) {
        this.resolver = resolver;
    }

    @Override
    public Verdict check(String host) {
        try {
            boolean allPublic = Stream.of(resolver.resolve(host)).allMatch(PublicAddresses::contains);
            return allPublic ? Verdict.ALLOWED : Verdict.BLOCKED;
        } catch (UnknownHostException e) {
            return Verdict.UNKNOWN_HOST;
        }
    }
}
