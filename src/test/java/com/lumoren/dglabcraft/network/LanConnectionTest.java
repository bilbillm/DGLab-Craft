package com.lumoren.dglabcraft.network;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.lumoren.dglabcraft.config.ModConfig;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;
import org.junit.jupiter.api.Test;
import java.net.URI;
import java.net.ServerSocket;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import static org.junit.jupiter.api.Assertions.*;

import com.lumoren.dglabcraft.feedback.Effect;
import static com.lumoren.dglabcraft.network.RelayConnectionTest.until;

class LanConnectionTest {
    static class Phone extends WebSocketClient {
        final LinkedBlockingQueue<JsonObject> frames = new LinkedBlockingQueue<>();
        Phone(URI uri) { super(uri); }
        @Override public void onOpen(ServerHandshake handshake) {}
        @Override public void onMessage(String raw) { frames.add(JsonParser.parseString(raw).getAsJsonObject()); }
        @Override public void onClose(int code, String reason, boolean remote) {}
        @Override public void onError(Exception error) {}
        JsonObject next() throws Exception {
            var json = frames.poll(2, TimeUnit.SECONDS);
            assertNotNull(json);
            return json;
        }
        String command() throws Exception { return next().get("message").getAsString(); }
    }

    private static URI payload(String qr) {
        return URI.create(URLDecoder.decode(qr.split("#DGLAB-SOCKET#")[1], StandardCharsets.UTF_8));
    }

    @Test void occupiedPortHandshakeLimitsAndDisconnectThroughProductionClient() throws Exception {
        ModConfig.SPEC.setConfig(CommentedConfig.inMemory());
        ModConfig.WS_RELAY_ENABLED.set(false);
        ModConfig.WS_ENABLED.set(true);
        ModConfig.WS_HOST.set("192.168.1.2");
        FeedbackClient client = new FeedbackClient();
        try (ServerSocket occupied = new ServerSocket(0)) {
            ModConfig.WS_PORT.set(occupied.getLocalPort());
            assertTrue(client.connection().qrUrl().isEmpty());
            client.start();
            until(() -> !client.connection().qrUrl().isEmpty());
            URI url = payload(client.connection().qrUrl());
            assertNotEquals(occupied.getLocalPort(), url.getPort());
            assertTrue(url.getPort() > 0);
            assertEquals(client.view().port(), url.getPort());
            String controller = url.getPath().substring(1);
            Phone phone = new Phone(URI.create("ws://127.0.0.1:" + url.getPort() + url.getPath()));
            try {
                assertTrue(phone.connectBlocking(3, TimeUnit.SECONDS));
                String app = phone.next().get("clientId").getAsString();
                phone.send(DeviceLink.frame("bind", controller, app, "DGLAB"));
                JsonObject ack = phone.next();
                assertEquals(app, ack.get("targetId").getAsString());
                assertEquals("200", ack.get("message").getAsString());
                until(() -> client.connection().connected());
                assertEquals(0, client.connection().limits().a);
                assertTrue(client.connection().qrUrl().isEmpty());
                var hit = Effect.damage("mob", 20, 20, 1);
                client.advance().request(hit);
                assertFalse(client.view().output().active());
                phone.send(DeviceLink.frame("msg", controller, "other", "strength-0+0+200+200"));
                phone.send(DeviceLink.frame("msg", controller, app, "strength-1+2+40"));
                until(() -> client.connection().limits().a == 40);
                assertEquals(0, client.connection().limits().b);
                phone.send(DeviceLink.frame("msg", app, controller, "strength-0+0+40+60"));
                until(() -> client.connection().limits().b == 60);
                ModConfig.MAX_INTENSITY_PERCENTAGE.set(0.0);
                client.advance().request(hit);
                assertFalse(client.view().output().active());
                ModConfig.MAX_INTENSITY_PERCENTAGE.set(50.0);
                client.advance().request(hit);
                assertEquals("clear-1", phone.command());
                assertEquals("clear-2", phone.command());
                assertTrue(phone.command().startsWith("pulse-A:["));
                assertTrue(phone.command().startsWith("pulse-B:["));
                assertEquals("strength-1+2+20", phone.command());
                assertEquals("strength-2+2+30", phone.command());
                assertEquals(20, client.view().output().a.intensity);
                assertEquals(30, client.view().output().b.intensity);
                client.endWorld();
                assertEquals("strength-1+2+0", phone.command());
                assertEquals("strength-2+2+0", phone.command());
                assertEquals("clear-1", phone.command());
                assertEquals("clear-2", phone.command());
                client.advance().request(hit);
            } finally { phone.closeBlocking(); }
            until(() -> !client.connection().qrUrl().isEmpty());
            assertNotEquals(url, payload(client.connection().qrUrl()));
            assertFalse(client.view().output().active());
            assertEquals(0, client.connection().limits().a);
        } finally {
            client.stop();
            ModConfig.SPEC.setConfig(null);
        }
        assertTrue(client.connection().qrUrl().isEmpty());
    }

    @Test void unboundPhoneExpiresAndItsCodeCannotBeReused() throws Exception {
        try (LanConnection link = new LanConnection("192.168.1.2", 0, 300)) {
            link.start();
            until(() -> !link.snapshot().qrUrl().isEmpty());
            URI url = payload(link.snapshot().qrUrl());
            URI address = URI.create("ws://127.0.0.1:" + url.getPort() + url.getPath());
            Phone abandoned = new Phone(address);
            try {
                assertTrue(abandoned.connectBlocking(3, TimeUnit.SECONDS));
                assertEquals("targetId", abandoned.command());
                until(abandoned::isClosed);
                assertFalse(link.hasSocket());
                assertNotEquals(url, payload(link.snapshot().qrUrl()));
                Phone stale = new Phone(address);
                try {
                    stale.connectBlocking(3, TimeUnit.SECONDS);
                    until(stale::isClosed);
                    assertTrue(stale.frames.isEmpty());
                } finally { stale.closeBlocking(); }
            } finally { abandoned.closeBlocking(); }
        }
    }
}
