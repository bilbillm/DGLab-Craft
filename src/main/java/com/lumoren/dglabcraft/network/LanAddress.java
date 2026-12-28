package com.lumoren.dglabcraft.network;

import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.*;

public final class LanAddress {
    private static final java.util.logging.Logger LOGGER = java.util.logging.Logger.getLogger(LanAddress.class.getName());
    private LanAddress() {}

    public static boolean valid(String host) {
        if (host == null || host.length() > 15) return false;
        String[] parts = host.split("\\.", -1);
        if (parts.length != 4) return false;
        for (String part : parts) {
            if (!part.matches("0|[1-9][0-9]{0,2}") || Integer.parseInt(part) > 255) return false;
        }
        int first = Integer.parseInt(parts[0]);
        return first > 0 && first < 224 && first != 127;
    }

    private static String getLocalIpAddress() {
        List<LocalAddressCandidate> candidates = new ArrayList<>();
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (ni.isLoopback() || !ni.isUp()) continue;

                for (InetAddress addr : Collections.list(ni.getInetAddresses())) {
                    if (addr instanceof java.net.Inet4Address) {
                        String ip = addr.getHostAddress();
                        // 只返回局域网IP: 10.x.x.x, 172.16-31.x.x, 192.168.x.x
                        if (isPrivateIpv4(ip)) {
                            candidates.add(new LocalAddressCandidate(
                                ip,
                                ni.getName(),
                                ni.getDisplayName(),
                                ni.isVirtual(),
                                ni.supportsMulticast()
                            ));
                        }
                    }
                }
            }
        } catch (Exception e) {
            LOGGER.warning("Cannot select a LAN address");
        }

        String selectedIp = chooseBestLocalIpAddress(candidates);
        if (selectedIp != null) {
            return selectedIp;
        }
        return "127.0.0.1";
    }

    static String chooseBestLocalIpAddress(List<LocalAddressCandidate> candidates) {
        return candidates.stream()
            .filter(candidate -> candidate != null && isPrivateIpv4(candidate.ip()))
            .min(Comparator.comparingInt(LanAddress::scoreLocalAddressCandidate))
            .map(LocalAddressCandidate::ip)
            .orElse(null);
    }

    private static int scoreLocalAddressCandidate(LocalAddressCandidate candidate) {
        int score = 0;
        String descriptor = ((candidate.name() == null ? "" : candidate.name()) + " " +
            (candidate.displayName() == null ? "" : candidate.displayName())).toLowerCase(Locale.ROOT);

        if (candidate.virtualInterface() || containsVirtualAdapterMarker(descriptor)) {
            score += 1000;
        }
        if (!candidate.supportsMulticast()) {
            score += 100;
        }
        if (descriptor.contains("wi-fi") || descriptor.contains("wifi") || descriptor.contains("wlan") ||
            descriptor.contains("ethernet") || descriptor.contains("realtek") || descriptor.contains("intel")) {
            score -= 100;
        }
        if (candidate.ip().startsWith("192.168.")) {
            score -= 20;
        } else if (candidate.ip().startsWith("10.")) {
            score -= 10;
        }

        return score;
    }

    private static boolean containsVirtualAdapterMarker(String descriptor) {
        return descriptor.contains("virtual")
            || descriptor.contains("vmware")
            || descriptor.contains("vmnet")
            || descriptor.contains("virtualbox")
            || descriptor.contains("hyper-v")
            || descriptor.contains("wsl")
            || descriptor.contains("docker")
            || descriptor.contains("tailscale")
            || descriptor.contains("zerotier")
            || descriptor.contains("loopback")
            || descriptor.contains("tap")
            || descriptor.contains("tun");
    }

    private static boolean isPrivateIpv4(String ip) {
        if (ip == null || ip.trim().isEmpty()) {
            return false;
        }
        if (ip.startsWith("10.") || ip.startsWith("192.168.")) {
            return true;
        }
        if (!ip.startsWith("172.")) {
            return false;
        }
        String[] parts = ip.split("\\.");
        if (parts.length < 2) {
            return false;
        }
        try {
            int second = Integer.parseInt(parts[1]);
            return second >= 16 && second <= 31;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    static final class LocalAddressCandidate {
        private final String ip;
        private final String name;
        private final String displayName;
        private final boolean virtualInterface;
        private final boolean supportsMulticast;
        LocalAddressCandidate(String ip, String name, String displayName, boolean virtualInterface, boolean supportsMulticast) {
            this.ip = ip;
            this.name = name;
            this.displayName = displayName;
            this.virtualInterface = virtualInterface;
            this.supportsMulticast = supportsMulticast;
        }
        public String ip() { return ip; }
        public String name() { return name; }
        public String displayName() { return displayName; }
        public boolean virtualInterface() { return virtualInterface; }
        public boolean supportsMulticast() { return supportsMulticast; }

    }

    static String resolve(String configuredHost) {
        if (configuredHost != null) {
            configuredHost = configuredHost.trim();
            if (valid(configuredHost)) {
                return configuredHost;
            }
        }
        return getLocalIpAddress();
    }

}
