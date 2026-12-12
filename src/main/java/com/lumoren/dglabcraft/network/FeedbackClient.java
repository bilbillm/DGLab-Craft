package com.lumoren.dglabcraft.network;

import com.lumoren.dglabcraft.config.ModConfig;
import com.lumoren.dglabcraft.feedback.Commands;
import com.lumoren.dglabcraft.feedback.FeedbackEngine;
import com.lumoren.dglabcraft.util.WaveformManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.TimeUnit;
import static com.lumoren.dglabcraft.network.DeviceLink.*;

/** Client thread owns the engine. Network callbacks only publish immutable DeviceLink snapshots. */
public final class FeedbackClient {
    private static final Logger LOG = LoggerFactory.getLogger(FeedbackClient.class);
    private static final Snapshot IDLE = Snapshot.empty(State.IDLE);
    private static final FeedbackClient INSTANCE = new FeedbackClient();
    private final FeedbackEngine engine = new FeedbackEngine(FeedbackClient::now, this::send);
    private DeviceLink link;
    private Snapshot observed = IDLE;

    public static FeedbackClient getInstance() { return INSTANCE; }
    public static long now() { return TimeUnit.NANOSECONDS.toMillis(System.nanoTime()); }

    public void start() {
        if (!ModConfig.WS_ENABLED.get() || link != null) return;
        link = usesRelay() ? new RelayConnection(RelayConnection.OFFICIAL_ENDPOINT)
                : new LanConnection(ModConfig.WS_HOST.get(), ModConfig.WS_PORT.get(), 10000);
        link.start();
    }

    public void useRelay(boolean enabled) {
        stop();
        ModConfig.WS_RELAY_ENABLED.set(enabled);
        ModConfig.WS_ENABLED.set(true);
        ModConfig.save();
        start();
    }

    public void retry() { useRelay(usesRelay()); }

    public void stop() {
        if (link == null) return;
        endWorld();
        link.close();
        link = null;
        observed = IDLE;
        engine.disconnect();
    }

    public void endWorld() {
        if (engine.snapshot().active()) engine.stop();
    }

    public void silence() {
        advance();
        if (observed.connected()) engine.stop();
    }

    /** Take one consistent input sample for this tick. No unbounded inbound queue. */
    public FeedbackEngine advance() {
        Snapshot current = connection();
        if (observed.session() != current.session()) engine.disconnect();
        observed = current;
        if (current.connected()) {
            engine.advance(current.limits(), ModConfig.MAX_INTENSITY_PERCENTAGE.get(), ModConfig.SYNC_CHANNELS.get());
        }
        return engine;
    }

    private boolean send(FeedbackEngine.Plan plan) {
        if (link == null || !observed.connected()) return false;
        try {
            var commands = Commands.encode(plan, WaveformManager.getInstance()::getWaveform);
            return link.send(observed, commands);
        } catch (IllegalArgumentException invalid) {
            LOG.warn("Rejected invalid waveform", invalid);
            return false;
        }
    }

    public record View(Snapshot connection, FeedbackEngine.Snapshot output, long now, boolean relay,
                       String host, int port, boolean socket) {
        public boolean isConnected() { return connection.connected(); }
        public boolean isRunning() { return isConnected() || connection.state() == State.WAITING_FOR_APP; }
        public boolean isWaitingForAppBind() { return !relay && socket && !isConnected(); }
        public FeedbackEngine.Channel channel(String id) { return "A".equals(id) ? output.a : output.b; }
    }

    public View view() {
        Snapshot current = connection();
        var output = current.connected() && observed.session() == current.session()
                ? engine.snapshot() : FeedbackEngine.Snapshot.IDLE;
        LanConnection lan = link instanceof LanConnection local ? local : null;
        boolean socket = lan != null ? lan.hasSocket() : current.connected() || current.state() == State.WAITING_FOR_APP;
        return new View(current, output, now(), usesRelay(), lan == null ? "" : lan.host(), lan == null ? 0 : lan.port(), socket);
    }

    public Snapshot observed() { return observed; }
    public Snapshot connection() { return link == null ? IDLE : link.snapshot(); }
    public boolean usesRelay() { return link == null ? ModConfig.WS_RELAY_ENABLED.get() : link instanceof RelayConnection; }
}
