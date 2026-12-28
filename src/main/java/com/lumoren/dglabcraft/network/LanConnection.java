package com.lumoren.dglabcraft.network;

import com.google.gson.JsonParser;
import org.java_websocket.WebSocket;
import org.java_websocket.handshake.ClientHandshake;
import org.java_websocket.server.WebSocketServer;

import java.net.BindException;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import static com.lumoren.dglabcraft.network.DeviceLink.*;

/** One listener per route, one pending or bound phone, one timer owned by that phone. */
final class LanConnection implements DeviceLink {
    private static final java.util.logging.Logger LOG = java.util.logging.Logger.getLogger(LanConnection.class.getName());
    private final ScheduledThreadPoolExecutor worker = new ScheduledThreadPoolExecutor(1, r -> {
        Thread thread = new Thread(r, "DGLabCraft-LAN");
        thread.setDaemon(true);
        return thread;
    });
    private final int timeoutMillis;
    private volatile Snapshot snapshot = Snapshot.empty(State.IDLE);
    private volatile int port;
    private volatile String host;
    private WebSocketServer server;
    private WebSocket phone;
    private ScheduledFuture<?> timer;
    private String controller, peer;

    LanConnection(String configuredHost, int port, int timeoutMillis) {
        this.host = configuredHost;
        this.port = port >= 0 && port <= 65535 ? port : 0;
        this.timeoutMillis = timeoutMillis;
        worker.setRemoveOnCancelPolicy(true);
    }

    @Override public synchronized void start() {
        if (snapshot.state() != State.IDLE) return;
        snapshot = Snapshot.empty(State.CONNECTING);
        worker.execute(() -> {
            String resolved = LanAddress.resolve(host);
            synchronized (this) {
                if (worker.isShutdown()) return;
                host = resolved;
                if (LanAddress.valid(host)) listen();
                else snapshot = Snapshot.empty(State.IDLE);
            }
        });
    }

    private void listen() {
        server = new WebSocketServer(new InetSocketAddress(port), 1) {
            @Override public void onStart() {
                synchronized (LanConnection.this) {
                    if (server != this) return;
                    port = getPort();
                    rotate();
                }
            }
            @Override public void onOpen(WebSocket conn, ClientHandshake request) {
                accept(this, conn, request.getResourceDescriptor());
            }
            @Override public void onMessage(WebSocket conn, String message) { receive(conn, message); }
            @Override public void onClose(WebSocket conn, int code, String reason, boolean remote) { release(conn); }
            @Override public void onError(WebSocket conn, Exception error) {
                if (conn == null) failed(this, error);
                else conn.close();
            }
        };
        server.start();
    }

    private synchronized void failed(WebSocketServer failed, Exception error) {
        if (server != failed) return;
        server = null;
        clearPhone();
        snapshot = Snapshot.empty(State.CONNECTING);
        worker.execute(() -> {
            stopServer(failed);
            synchronized (this) {
                if (worker.isShutdown()) return;
                if (port != 0 && error instanceof BindException) {
                    port = 0;
                    listen();
                } else {
                    snapshot = Snapshot.empty(State.IDLE);
                    LOG.warning("LAN listener unavailable: " + error.getClass().getSimpleName());
                }
            }
        });
    }

    private void rotate() {
        controller = UUID.randomUUID().toString();
        snapshot = Snapshot.waiting("ws://" + host + ":" + port + "/" + controller);
    }

    private synchronized void accept(WebSocketServer owner, WebSocket conn, String path) {
        if (server != owner || phone != null || snapshot.state() != State.WAITING_FOR_APP
                || !path.equals("/" + controller)) {
            conn.close(1008, "Pairing unavailable");
            return;
        }
        phone = conn;
        peer = UUID.randomUUID().toString();
        timer = worker.schedule(() -> expire(conn), timeoutMillis, TimeUnit.MILLISECONDS);
        conn.send(frame("bind", peer, "", "targetId"));
    }

    private synchronized void expire(WebSocket conn) {
        if (conn == phone && !snapshot.connected()) {
            release(conn);
            conn.close(1008, "Bind timeout");
        }
    }

    private synchronized void receive(WebSocket conn, String raw) {
        if (phone != conn || raw.length() > 4096) return;
        try {
            com.google.gson.JsonObject json = new JsonParser().parse(raw).getAsJsonObject();
            String type = text(json, "type"), body = text(json, "message");
            String client = text(json, "clientId"), target = text(json, "targetId");
            if ("bind".equals(type) && "DGLAB".equals(body) && controller.equals(client) && peer.equals(target)) {
                conn.send(frame("bind", controller, peer, "200"));
                if (snapshot.connected()) return;
                snapshot = snapshot.bind(peer);
                timer.cancel(false);
                timer = worker.scheduleAtFixedRate(() -> heartbeat(conn), 60, 60, TimeUnit.SECONDS);
            } else if (snapshot.connected() && matches(client, target, controller, peer)) {
                if ("msg".equals(type)) snapshot = snapshot.report(body);
                if ("break".equals(type)) {
                    release(conn);
                    conn.close();
                }
            }
        } catch (RuntimeException ignored) {
            // Malformed messages cannot change the pairing or the last valid limits.
        }
    }

    private synchronized void heartbeat(WebSocket owner) {
        if (owner != phone || !snapshot.connected()) return;
        try { owner.send(frame("heartbeat", controller, peer, "200")); }
        catch (RuntimeException failed) {
            release(owner);
            owner.close();
        }
    }

    private void clearPhone() {
        if (timer != null) timer.cancel(false);
        timer = null;
        phone = null;
        peer = null;
    }

    private synchronized void release(WebSocket owner) {
        if (phone != owner) return;
        clearPhone();
        if (server != null) rotate();
    }

    @Override public Snapshot snapshot() { return snapshot; }
    int port() { return port; }
    String host() { return host; }
    synchronized boolean hasSocket() { return phone != null && phone.isOpen(); }

    @Override public synchronized boolean send(Snapshot expected, List<String> commands) {
        if (!accepts(snapshot, expected, commands) || phone == null || !phone.isOpen()) return false;
        try {
            for (String command : commands) phone.send(frame("msg", controller, peer, command));
            return true;
        } catch (RuntimeException failed) {
            WebSocket dead = phone;
            release(dead);
            dead.close();
            return false;
        }
    }

    @Override public void close() {
        WebSocketServer previous;
        synchronized (this) {
            previous = server;
            server = null;
            clearPhone();
            snapshot = Snapshot.empty(State.STOPPED);
            worker.shutdown();
        }
        // stop() joins the selector, whose onClose also takes this monitor.
        if (previous != null) stopServer(previous);
    }

    private static void stopServer(WebSocketServer server) {
        try { server.stop(1000); }
        catch (InterruptedException interrupted) { Thread.currentThread().interrupt(); }
        catch (RuntimeException error) { LOG.warning("LAN shutdown failed"); }
    }
}
