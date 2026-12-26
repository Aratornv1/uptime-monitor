package com.uptimemonitor.net;

import java.net.InetAddress;

/** A block of IP addresses, such as {@code 10.0.0.0/8}. */
record AddressRange(InetAddress start, int prefixLength) {

    /** @param text an IP address and a prefix length; names are not allowed, so there is no DNS request */
    static AddressRange parse(String text) {
        String[] parts = text.split("/");
        try {
            return new AddressRange(InetAddress.ofLiteral(parts[0]), Integer.parseInt(parts[1]));
        } catch (ArrayIndexOutOfBoundsException | NumberFormatException e) {
            throw new IllegalArgumentException("Not an address range: " + text, e);
        }
    }

    boolean contains(InetAddress address) {
        byte[] network = start.getAddress();
        byte[] candidate = address.getAddress();
        if (network.length != candidate.length) {
            return false;
        }
        for (int bit = 0; bit < prefixLength; bit++) {
            int mask = 0x80 >>> (bit % 8);
            if ((network[bit / 8] & mask) != (candidate[bit / 8] & mask)) {
                return false;
            }
        }
        return true;
    }
}
