package com.uptimemonitor.net;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.uptimemonitor.net.TargetPolicy.Verdict;
import java.net.InetAddress;
import java.net.UnknownHostException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PublicOnlyPolicyTest {

    /** Real addresses are parsed without DNS, so these tests work without a network. */
    private final TargetPolicy literals = new PublicOnlyPolicy(
            host -> new InetAddress[] {InetAddress.ofLiteral(host.replace("[", "").replace("]", ""))});

    @ParameterizedTest
    @ValueSource(strings = {
        "127.0.0.1", "127.255.255.254", "10.0.0.1", "172.16.0.1", "172.31.255.255", "192.168.1.1", "100.64.0.1",
        "169.254.169.254", "0.0.0.0", "224.0.0.1", "255.255.255.255", "[::]", "[::1]", "[fc00::1]", "[fe80::1]",
        "[ff02::1]", "[::ffff:127.0.0.1]", "[::ffff:10.0.0.1]", "[::127.0.0.1]", "[64:ff9b::7f00:1]",
        "[2002:7f00:1::1]", "[2001:0:4136:e378::1]", "[2001:db8::1]"
    })
    void blocksPrivateAndReservedAddresses(String host) {
        assertEquals(Verdict.BLOCKED, literals.check(host));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "1.1.1.1", "8.8.8.8", "100.128.0.1", "172.32.0.1", "192.169.0.1", "[2606:4700::1111]",
        "[::ffff:8.8.8.8]", "[2a00:1450:4001:800::200e]"
    })
    void allowsPublicAddresses(String host) {
        assertEquals(Verdict.ALLOWED, literals.check(host));
    }

    @Test
    void blocksANameWithAnyPrivateAddress() {
        TargetPolicy mixed = new PublicOnlyPolicy(_ -> new InetAddress[] {
            InetAddress.ofLiteral("8.8.8.8"), InetAddress.ofLiteral("10.0.0.1")
        });

        assertEquals(Verdict.BLOCKED, mixed.check("example.com"));
    }

    @Test
    void reportsAnUnknownName() {
        TargetPolicy unknown = new PublicOnlyPolicy(host -> {
            throw new UnknownHostException(host);
        });

        assertEquals(Verdict.UNKNOWN_HOST, unknown.check("missing.invalid"));
    }
}
