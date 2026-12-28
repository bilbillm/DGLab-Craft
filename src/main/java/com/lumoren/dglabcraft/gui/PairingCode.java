package com.lumoren.dglabcraft.gui;

import com.lumoren.dglabcraft.network.DeviceLink;
import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;

/** Client-screen preference only. Never store a pairing token or restart the transport here. */
public final class PairingCode {
    private static boolean compatible;

    private PairingCode() {}

    public static String actionKey() {
        return compatible ? "show_standard" : "show_compatible";
    }

    public static void toggle() {
        compatible = !compatible;
    }

    public static String current(DeviceLink.Snapshot link) {
        if (link.state() != DeviceLink.State.WAITING_FOR_APP) return "";
        String code = link.qrUrl();
        if (!compatible || code.isEmpty()) return code;

        // DG-LAB's older SOCKET example uses a literal URL after the second '#'.
        // The standard code already contains the actual bound port and current controller ID.
        int start = code.lastIndexOf('#') + 1;
        if (start == 0) return "";
        try {
            return code.substring(0, start) + URLDecoder.decode(code.substring(start), "UTF-8");
        } catch (UnsupportedEncodingException impossible) {
            throw new AssertionError(impossible);
        } catch (IllegalArgumentException malformed) {
            return "";
        }
    }
}
