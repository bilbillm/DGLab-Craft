package com.lumoren.dglabcraft.network;

import com.lumoren.dglabcraft.config.DGLabConfig;
import com.lumoren.dglabcraft.feedback.Commands;
import com.lumoren.dglabcraft.feedback.FeedbackEngine;
import com.lumoren.dglabcraft.util.WaveformManager;

import java.util.concurrent.TimeUnit;
import static com.lumoren.dglabcraft.network.DeviceLink.*;

/** Client thread owns the engine. Network callbacks only publish immutable DeviceLink snapshots. */
public final class FeedbackClient {
    private static final java.util.logging.Logger LOG = java.util.logging.Logger.getLogger(FeedbackClient.class.getName());
    private static final Snapshot IDLE = Snapshot.empty(State.IDLE);
    private static final FeedbackClient INSTANCE = new FeedbackClient();
    private final FeedbackEngine engine = new FeedbackEngine(FeedbackClient::now, this::send);
    private boolean hook;
    private volatile DeviceLink link;
    private Snapshot observed = IDLE;

    public static FeedbackClient getInstance() { return INSTANCE; }
    public static long now() { return TimeUnit.NANOSECONDS.toMillis(System.nanoTime()); }

    public void start() {
        if (!DGLabConfig.WS_ENABLED.get() || link != null) return;
        link = usesRelay() ? new RelayConnection(RelayConnection.OFFICIAL_ENDPOINT)
                : new LanConnection(DGLabConfig.WS_HOST.get(), DGLabConfig.WS_PORT.get(), 10000);
        link.start();
        if (!hook) {
            hook = true;
            Runtime.getRuntime().addShutdownHook(new Thread(this::stop, "DGLabCraft-Shutdown"));
        }
    }

    public void useRelay(boolean enabled) {
        stop();
        DGLabConfig.WS_RELAY_ENABLED.set(enabled);
        DGLabConfig.WS_ENABLED.set(true);
        DGLabConfig.save();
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
            engine.advance(current.limits(), DGLabConfig.MAX_INTENSITY_PERCENTAGE.get(), DGLabConfig.SYNC_CHANNELS.get());
        }
        return engine;
    }

    private boolean send(FeedbackEngine.Plan plan) {
        if (link == null || !observed.connected()) return false;
        try {
            java.util.List<String> commands = Commands.encode(plan, WaveformManager.getInstance()::getWaveform);
            return link.send(observed, commands);
        } catch (IllegalArgumentException invalid) {
            LOG.warning("Rejected invalid waveform");
            return false;
        }
    }

    public static final class View {
        private final Snapshot connection;
        private final FeedbackEngine.Snapshot output;
        private final long now;
        private final boolean relay;
        private final String host;
        private final int port;
        private final boolean socket;
        View(Snapshot connection, FeedbackEngine.Snapshot output, long now, boolean relay,
                       String host, int port, boolean socket) {
            this.connection = connection;
            this.output = output;
            this.now = now;
            this.relay = relay;
            this.host = host;
            this.port = port;
            this.socket = socket;
        }
        public Snapshot connection() { return connection; }
        public FeedbackEngine.Snapshot output() { return output; }
        public long now() { return now; }
        public boolean relay() { return relay; }
        public String host() { return host; }
        public int port() { return port; }
        public boolean socket() { return socket; }


        // Compatibility with the loader-specific HUD and diagnostics. Read only one snapshot per frame.
        public boolean hasClientSocketConnection() { return socket; }
        public String resolveConnectionHost() { return relay ? "ws.dungeon-lab.cn" : host; }
        public int getPort() { return relay ? 443 : port; }
        public String getConnectedClientId() { return null; }
        public String getTargetId() { return isConnected() ? connection.peerId() : null; }
        public int getAppAMaxStrength() { return connection.limits().a; }
        public int getAppBMaxStrength() { return connection.limits().b; }
        public double getChannelAIntensity() { return output.a.intensity; }
        public double getChannelBIntensity() { return output.b.intensity; }
        public String getChannelAStatus() { return output.a.status(); }
        public String getChannelBStatus() { return output.b.status(); }
        public boolean isChannelRuntimeActive(String id) { return channel(id).active(); }
        public String getChannelRuntimeDetail(String id) { return channel(id).detail; }
        public String getChannelRuntimeWaveform(String id) { return channel(id).wave; }
        public int getChannelRuntimeIntensity(String id) { return channel(id).intensity; }
        public long getChannelRuntimeRemainingMillis(String id) { return channel(id).remaining(now); }
        public com.lumoren.dglabcraft.feedback.Effect.Source getChannelRuntimeSource(String id) { return channel(id).source; }
        private FeedbackEngine.Channel sync() { return !output.synced ? FeedbackEngine.Channel.IDLE : output.a.active() ? output.a : output.b; }
        public boolean isSyncRuntimeActive() { return sync().active(); }
        public com.lumoren.dglabcraft.feedback.Effect.Source getSyncRuntimeSource() { return sync().source; }
        public String getSyncRuntimeDetail() { return sync().detail; }
        public String getSyncRuntimeWaveform() { return sync().wave; }
        public long getSyncRuntimeRemainingMillis() { return sync().remaining(now); }
        public boolean hasActiveEffects() { return output.active(); }
        public boolean hasLiveOutput() { return output.active(); }
        public boolean isPulsePreviewActive(String id) { return channel(id).active(); }
        public String getPulsePreviewWaveform(String id) { return channel(id).wave; }
        public long getPulsePreviewRemainingMillis(String id) { return channel(id).remaining(now); }
        public boolean isConnected() { return connection.connected(); }
        public boolean isRunning() { return isConnected() || connection.state() == State.WAITING_FOR_APP; }
        public boolean isWaitingForAppBind() { return !relay && socket && !isConnected(); }
        public FeedbackEngine.Channel channel(String id) { return "A".equals(id) ? output.a : output.b; }
    }

    public View view() {
        Snapshot current = connection();
        FeedbackEngine.Snapshot output = current.connected() && observed.session() == current.session()
                ? engine.snapshot() : FeedbackEngine.Snapshot.IDLE;
        LanConnection lan = link instanceof LanConnection ? (LanConnection) link : null;
        boolean socket = lan != null ? lan.hasSocket() : current.connected() || current.state() == State.WAITING_FOR_APP;
        return new View(current, output, now(), usesRelay(), lan == null ? "" : lan.host(), lan == null ? 0 : lan.port(), socket);
    }

    public Snapshot observed() { return observed; }
    public Snapshot connection() { return link == null ? IDLE : link.snapshot(); }
    public boolean usesRelay() { return link == null ? DGLabConfig.WS_RELAY_ENABLED.get() : link instanceof RelayConnection; }
}
