package com.lumoren.dglabcraft.network;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.util.List;

class LanAddressTest {
    // ===== chooseBestLocalIpAddress =====

    @Test
    void chooseBestLocalIpAddress_prefersPhysicalLanOverVirtualAdapter() {
        var vmwareAddress = new LanAddress.LocalAddressCandidate(
            "192.168.6.1",
            "eth7",
            "VMware Network Adapter VMnet1",
            true,
            false
        );
        var wlanAddress = new LanAddress.LocalAddressCandidate(
            "192.168.31.25",
            "wlan0",
            "Intel(R) Wi-Fi 6 AX201",
            false,
            true
        );

        assertEquals("192.168.31.25", LanAddress.chooseBestLocalIpAddress(List.of(vmwareAddress, wlanAddress)));
    }

    @Test
    void chooseBestLocalIpAddress_ignoresPublicAndLoopbackAddresses() {
        var publicAddress = new LanAddress.LocalAddressCandidate(
            "8.8.8.8",
            "eth0",
            "Ethernet",
            false,
            true
        );
        var loopbackAddress = new LanAddress.LocalAddressCandidate(
            "127.0.0.1",
            "lo",
            "Loopback",
            false,
            false
        );

        assertNull(LanAddress.chooseBestLocalIpAddress(List.of(publicAddress, loopbackAddress)));
    }
}
