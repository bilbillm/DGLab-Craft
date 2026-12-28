package com.lumoren.dglabcraft.feedback;

import java.util.function.LongSupplier;
import static com.lumoren.dglabcraft.feedback.Effect.Source;

/** Owned by the game thread. No transport callbacks, background timers or deferred requests. */
public final class FeedbackEngine {
    public interface Output {
        /** True only when the entire plan was accepted by the same connection. */
        boolean submit(Plan plan);
    }

    public static final class Channel {
        public static final Channel IDLE = new Channel(null, 0, 0);
        public final Source source;
        public final String detail, wave;
        public final int intensity;
        private final long until;

        private Channel(Effect effect, int intensity, long until) {
            source = effect == null ? Source.NONE : effect.source;
            detail = effect == null ? "" : effect.detail;
            wave = effect == null ? "" : effect.wave;
            this.intensity = intensity;
            this.until = until;
        }

        private Channel(Channel old, int intensity) {
            source = old.source;
            detail = old.detail;
            wave = old.wave;
            this.intensity = intensity;
            until = old.until;
        }

        public boolean active() { return source != Source.NONE; }
        public long remaining(long now) { return active() ? Math.max(0, until - now) : 0; }
        public String status() { return active() ? wave : "Idle"; }

        private Channel limited(long now, int cap) {
            if (remaining(now) == 0 || cap == 0) return IDLE;
            return intensity > cap ? new Channel(this, cap) : this;
        }
    }

    public static final class Snapshot {
        public static final Snapshot IDLE = new Snapshot(Channel.IDLE, Channel.IDLE, false);
        public final Channel a, b;
        public final boolean synced;

        private Snapshot(Channel a, Channel b, boolean synced) {
            this.a = a;
            this.b = b;
            this.synced = synced && a.active() && b.active();
        }

        public boolean active() { return a.active() || b.active(); }
    }

    public enum Action { KEEP, STOP, ADJUST, REPLACE, REFRESH }

    public static final class Plan {
        public final Snapshot next;
        public final Action a, b;

        private Plan(Snapshot next, Action a, Action b) {
            this.next = next;
            this.a = a;
            this.b = b;
        }
    }

    private static final Plan STOP = new Plan(Snapshot.IDLE, Action.STOP, Action.STOP);
    private final Output output;
    private final LongSupplier clock;
    private Snapshot state = Snapshot.IDLE;
    private int capA, capB;
    private boolean sync;
    private boolean needsStop;

    public FeedbackEngine(LongSupplier clock, Output output) {
        this.clock = clock;
        this.output = output;
    }

    public Snapshot snapshot() { return state; }

    /** A new peer must report its own limits. Never send a previous peer's plan to it. */
    public void disconnect() {
        state = Snapshot.IDLE;
        capA = capB = 0;
        needsStop = false;
    }

    public void stop() {
        state = Snapshot.IDLE;
        needsStop = !output.submit(STOP);
    }

    /** Advance leases independently, including while one channel has a continuing effect. */
    public void advance(Limits limits, double percentage, boolean synchronizedChannels) {
        capA = Limits.effective(limits.a, percentage);
        capB = Limits.effective(limits.b, percentage);
        boolean changed = sync != synchronizedChannels;
        sync = synchronizedChannels;
        if (needsStop || changed && state.active()) {
            stop();
            return;
        }
        if (!state.active()) return;
        long now = clock.getAsLong();
        reconcile(state.a.limited(now, capA), state.b.limited(now, capB));
    }

    public void cancel(Source source, String detail) {
        reconcile(keepUnless(state.a, source, detail), keepUnless(state.b, source, detail));
    }

    private static Channel keepUnless(Channel old, Source source, String detail) {
        return old.source == source && old.detail.equals(detail) ? Channel.IDLE : old;
    }

    private void reconcile(Channel a, Channel b) {
        if (a == state.a && b == state.b) return;
        commit(new Plan(new Snapshot(a, b, state.synced), change(state.a, a), change(state.b, b)));
    }

    private static Action change(Channel old, Channel next) {
        if (old == next) return Action.KEEP;
        return next.active() ? Action.ADJUST : Action.STOP;
    }

    public void request(Effect effect) {
        if (effect == null || needsStop) return;
        int a = sync || effect.source == Source.DAMAGE ? effect.intensity(capA) : 0;
        int b = sync || effect.source != Source.DAMAGE ? effect.intensity(capB) : 0;
        if (a == 0 && b == 0) return;
        long now = clock.getAsLong();
        if ((a > 0 && blocks(state.a, effect, now)) || (b > 0 && blocks(state.b, effect, now))) return;
        long until = now + effect.source.leaseTicks(effect.detail) * 50L;
        Channel nextA = a > 0 ? new Channel(effect, a, until) : state.a;
        Channel nextB = b > 0 ? new Channel(effect, b, until) : state.b;
        Action actionA = playback(state.a, nextA, now);
        Action actionB = playback(state.b, nextB, now);
        commit(new Plan(new Snapshot(nextA, nextB, sync && a > 0 && b > 0), actionA, actionB));
    }

    private static boolean blocks(Channel old, Effect effect, long now) {
        return old.remaining(now) > 0 && old.source.priority > effect.source.priority;
    }

    private static Action playback(Channel old, Channel next, long now) {
        if (old == next) return Action.KEEP;
        if (old.remaining(now) > 0 && old.source == next.source && old.wave.equals(next.wave)) return Action.REFRESH;
        return Action.REPLACE;
    }

    private void commit(Plan plan) {
        if (output.submit(plan)) state = plan.next;
        else stop(); // Partial output is uncertain. Retry only silence, never replay the event.
    }
}
