package com.uptimemonitor.net;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.util.List;
import java.util.stream.Stream;

/** Knows which IP addresses belong to the public internet. */
final class PublicAddresses {

    /** IPv4 blocks with a special purpose, from the IANA registry. */
    private static final List<AddressRange> SPECIAL_IPV4 = ranges(
            "0.0.0.0/8", "10.0.0.0/8", "100.64.0.0/10", "127.0.0.0/8", "169.254.0.0/16", "172.16.0.0/12",
            "192.0.0.0/24", "192.0.2.0/24", "192.88.99.0/24", "192.168.0.0/16", "198.18.0.0/15",
            "198.51.100.0/24", "203.0.113.0/24", "224.0.0.0/4", "240.0.0.0/4");

    /**
     * For IPv6 it is safer to list what is allowed: only global unicast addresses. Loopback, private,
     * and link-local addresses are all outside this block.
     */
    private static final AddressRange GLOBAL_IPV6 = AddressRange.parse("2000::/3");

    /** Parts of the global block that are reserved or that carry an IPv4 address inside. */
    private static final List<AddressRange> SPECIAL_IPV6 =
            ranges("2001::/23", "2001:db8::/32", "2002::/16", "3fff::/20");

    private PublicAddresses() {
    }

    static boolean contains(InetAddress address) {
        // Java already turns an IPv4 address written inside IPv6 (::ffff:127.0.0.1) into IPv4.
        if (address instanceof Inet4Address) {
            return SPECIAL_IPV4.stream().noneMatch(range -> range.contains(address));
        }
        return GLOBAL_IPV6.contains(address) && SPECIAL_IPV6.stream().noneMatch(range -> range.contains(address));
    }

    private static List<AddressRange> ranges(String... texts) {
        return Stream.of(texts).map(AddressRange::parse).toList();
    }
}
