package com.lumoren.dglabcraft.feedback;

import java.util.Locale;

/** Event intent. Only the engine turns an intent into per-channel output. */
public final class Effect {
    public enum Source {
        NONE(0), ENVIRONMENT(1), HEARTBEAT(2), DAMAGE(3);
        public final int priority;
        Source(int priority) { this.priority = priority; }

        public int leaseTicks(String detail) {
            String id = detail == null ? "" : detail.toLowerCase(Locale.ROOT);
            switch (this) {
                case HEARTBEAT: return 55;
                case ENVIRONMENT:
                    switch (id) {
                        case "portal": case "powder_snow": return 40;
                        case "nether": case "end": return 55;
                        default: return 45;
                    }
                case DAMAGE:
                    switch (id) {
                        case "onfire": case "infire": case "lava": case "hotfloor":
                        case "drown": case "freeze": return 30;
                        default: return 12;
                    }
                default: return 0;
            }
        }
    }

    public final Source source;
    public final String detail, wave;
    private final double amount;
    private final boolean absolute;

    private Effect(Source source, String detail, String wave, double amount, boolean absolute) {
        this.source = source;
        this.detail = detail;
        this.wave = wave;
        this.amount = amount;
        this.absolute = absolute;
    }

    public static Effect damage(String detail, double lost, double maxHealth, double multiplier) {
        if (!(maxHealth > 0) || !(lost > 0) || !(multiplier > 0)) return null;
        String wave = DamageTypes.waveform(detail);
        return new Effect(Source.DAMAGE, detail, "default".equals(wave) ? "beat" : wave,
                lost / maxHealth * 2 * multiplier, false);
    }

    public static int threshold(double maxHealth, double percent) {
        if (!Double.isFinite(maxHealth) || !Double.isFinite(percent) || maxHealth <= 0 || percent <= 0) return 0;
        return (int) Math.ceil(maxHealth * Math.min(100, (int) percent) / 100.0);
    }

    public static Effect heartbeat(double health, int threshold, double multiplier) {
        if (!(health > 0 && health <= threshold) || !(multiplier > 0)) return null;
        double fraction = 0.2 + (threshold - health) / threshold * 0.8;
        return new Effect(Source.HEARTBEAT, "low_health", "heartbeat", fraction * multiplier, false);
    }

    public static Effect environment(String detail, double value) {
        if (!(value > 0)) return null;
        switch (detail) {
            case "nether": return new Effect(Source.ENVIRONMENT, detail, "breath", value / 100, false);
            case "end": return new Effect(Source.ENVIRONMENT, detail, "tide", value / 100, false);
            case "portal": return new Effect(Source.ENVIRONMENT, detail, "pinch_intensify", value / 100, false);
            case "powder_snow": return new Effect(Source.ENVIRONMENT, detail, "fast_pinch", value, true);
            default: throw new IllegalArgumentException("Unknown environment " + detail);
        }
    }

    int intensity(int cap) {
        if (cap <= 0 || !Double.isFinite(amount) || amount <= 0) return 0;
        int value = (int) (absolute ? amount : amount * cap);
        return Math.min(cap, Math.max(source == Source.ENVIRONMENT ? 0 : 1, value));
    }
}
