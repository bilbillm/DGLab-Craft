package com.lumoren.dglabcraft.network;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;
import java.net.URI;
import java.util.List;
import static com.lumoren.dglabcraft.network.DeviceLink.*;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/** Owns the pairing lifecycle; callers send device commands without knowing relay IDs. */
public final class RelayConnection implements DeviceLink {
    public static final URI OFFICIAL_ENDPOINT = URI.create("wss://ws.dungeon-lab.cn/");
    private final URI endpoint;
    private final Object lock = new Object();
    private final ScheduledExecutorService worker = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread thread = new Thread(r, "DGLabCraft-Pairing"); thread.setDaemon(true); return thread;
    });
    private volatile Snapshot snapshot = Snapshot.empty(State.IDLE);
    private WebSocketClient socket;
    private String controllerId = "";
    private boolean started, closed;
    private int failures;

    public RelayConnection(URI endpoint) {
        Objects.requireNonNull(endpoint);
        boolean local = "127.0.0.1".equals(endpoint.getHost()) || "localhost".equals(endpoint.getHost());
        if (endpoint.getHost() == null || endpoint.getRawQuery() != null || endpoint.getFragment() != null
                || endpoint.getUserInfo() != null
                || !("wss".equals(endpoint.getScheme()) || local && "ws".equals(endpoint.getScheme()))) {
            throw new IllegalArgumentException("A secure WebSocket relay address is required");
        }
        this.endpoint = endpoint;
    }

    public void start() {
        synchronized (lock) {
            if (started || closed) return;
            started = true; snapshot = Snapshot.empty(State.CONNECTING);
            worker.execute(this::connect);
        }
    }

    private void connect() {
        synchronized (lock) {
            if (closed) return;
            controllerId = "";
            snapshot = Snapshot.empty(State.CONNECTING);
            WebSocketClient next = new WebSocketClient(endpoint, new org.java_websocket.drafts.Draft_6455(), null, 8000) {
                @Override public void onOpen(ServerHandshake handshake) { }
                @Override public void onMessage(String message) { receive(this, message); }
                @Override public void onClose(int code, String reason, boolean remote) { lost(this); }
                @Override public void onError(Exception error) { lost(this); }
            };
            socket = next;
            next.setConnectionLostTimeout(20);
            try {
                // The legacy library accepts a caller-provided socket. Use JSSE hostname checks for WSS.
                if ("wss".equals(endpoint.getScheme())) {
                    javax.net.ssl.SSLSocket tls = (javax.net.ssl.SSLSocket)
                            javax.net.ssl.SSLSocketFactory.getDefault().createSocket();
                    javax.net.ssl.SSLParameters parameters = tls.getSSLParameters();
                    parameters.setEndpointIdentificationAlgorithm("HTTPS");
                    tls.setSSLParameters(parameters);
                    next.setSocket(tls);
                }
                next.connect();
                worker.schedule(() -> {
                    lost(next, true);
                }, 8, TimeUnit.SECONDS);
            } catch (java.io.IOException | RuntimeException error) { worker.execute(() -> lost(next)); }
        }
    }

    private void receive(WebSocketClient source, String message) {
        if (message.length() > 4096) return;
        boolean drop = false;
        try {
            com.google.gson.JsonElement value = new JsonParser().parse(message);
            if (!value.isJsonObject()) return;
            JsonObject frame = value.getAsJsonObject();
            String type = text(frame, "type"), client = text(frame, "clientId");
            String peer = text(frame, "targetId"), body = text(frame, "message");
            synchronized (lock) {
                if (closed || source == null || socket != source) return;
                if ("bind".equals(type) && "targetId".equals(body) && peer.isEmpty()
                        && client.matches("[A-Za-z0-9-]{1,128}") && controllerId.isEmpty()) {
                    controllerId = client; failures = 0;
                    String base = endpoint.toString().replaceAll("/+$", "");
                    snapshot = Snapshot.waiting(base + "/" + controllerId);
                } else if ("bind".equals(type) && "200".equals(body)
                        && !controllerId.isEmpty() && controllerId.equals(client)
                        && peer.matches("[A-Za-z0-9-]{1,128}") && !peer.equals(client)
                        && snapshot.state() == State.WAITING_FOR_APP) {
                    snapshot = snapshot.bind(peer);
                } else if (snapshot.connected() && matches(client, peer, controllerId, snapshot.peerId())) {
                    if ("msg".equals(type)) snapshot = snapshot.report(body);
                    else if ("break".equals(type) || "error".equals(type)) drop = true;
                } else if ("error".equals(type) && (client.isEmpty() || client.equals(controllerId))) {
                    drop = true;
                }
            }
        } catch (RuntimeException malformed) { return; }
        if (drop) lost(source);
    }

    private void lost(WebSocketClient source) { lost(source, false); }

    private void lost(WebSocketClient source, boolean timeout) {
        synchronized (lock) {
            if (closed || source == null || socket != source || (timeout && !controllerId.isEmpty())) return;
            socket = null; controllerId = "";
            snapshot = Snapshot.empty(State.RETRYING);
            long delay = Math.min(15, 1L << Math.min(4, failures++));
            worker.schedule(this::connect, delay, TimeUnit.SECONDS);
        }
        source.close();
    }

    public Snapshot snapshot() { return snapshot; }

    @Override public boolean send(Snapshot expected, List<String> commands) {
        synchronized (lock) {
            if (closed || !accepts(snapshot, expected, commands) || socket == null || !socket.isOpen()) return false;
            try {
                for (String command : commands) {
                    socket.send(frame("msg", controllerId, snapshot.peerId(), command));
                }
                return true;
            } catch (RuntimeException failed) {
                WebSocketClient failedSocket = socket;
                worker.execute(() -> lost(failedSocket));
                return false;
            }
        }
    }

    @Override public void close() {
        WebSocketClient previous;
        synchronized (lock) {
            if (closed) return;
            closed = true; previous = socket; socket = null; controllerId = "";
            snapshot = Snapshot.empty(State.STOPPED); worker.shutdownNow();
        }
        if (previous != null) previous.close();
    }
}
