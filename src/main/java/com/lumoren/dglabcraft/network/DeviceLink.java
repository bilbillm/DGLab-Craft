package com.lumoren.dglabcraft.network;

import com.google.gson.JsonObject;
import com.lumoren.dglabcraft.feedback.Limits;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Transport threads publish one immutable, latest-value snapshot, never mutate the game. */
public interface DeviceLink extends AutoCloseable {
    enum State { IDLE, CONNECTING, WAITING_FOR_APP, CONNECTED, RETRYING, STOPPED }

    record Snapshot(State state, String qrUrl, String peerId, Object session, Limits limits) {
        static Snapshot empty(State state) { return new Snapshot(state, "", "", null, Limits.UNKNOWN); }
        static Snapshot waiting(String address) {
            String qr = "https://www.dungeon-lab.com/app-download.php#DGLAB-SOCKET#"
                    + URLEncoder.encode(address, StandardCharsets.UTF_8);
            return new Snapshot(State.WAITING_FOR_APP, qr, "", null, Limits.UNKNOWN);
        }
        Snapshot bind(String peer) {
            return new Snapshot(State.CONNECTED, "", peer, new Object(), Limits.UNKNOWN);
        }
        Snapshot report(String message) {
            Limits next = limits.report(message);
            return next == limits ? this : new Snapshot(state, qrUrl, peerId, session, next);
        }
        public boolean connected() { return state == State.CONNECTED; }
    }

    void start();
    Snapshot snapshot();
    /** Compare and enqueue under the same lock. Only silence may bypass a changed cap, never a changed session. */
    boolean send(Snapshot expected, List<String> commands);
    @Override void close();

    static boolean accepts(Snapshot current, Snapshot expected, List<String> commands) {
        if (!current.connected() || current.session() != expected.session()) return false;
        if (current == expected) return true;
        // Only unconditional stop commands are independent of the previous limits.
        return commands.stream().allMatch(command -> switch (command) {
            case "clear-1", "clear-2", "strength-1+2+0", "strength-2+2+0" -> true;
            default -> false;
        });
    }

    static String frame(String type, String client, String peer, String body) {
        JsonObject json = new JsonObject();
        json.addProperty("type", type);
        json.addProperty("clientId", client);
        json.addProperty("targetId", peer);
        json.addProperty("message", body);
        if ("bind".equals(type) && "200".equals(body)) json.addProperty("statusCode", 200);
        return json.toString();
    }

    static String text(JsonObject frame, String key) {
        return frame.has(key) && frame.get(key).isJsonPrimitive() ? frame.get(key).getAsString() : "";
    }

    static boolean matches(String client, String peer, String controller, String phone) {
        return (client.equals(controller) && peer.equals(phone)) || (peer.equals(controller) && client.equals(phone));
    }
}
