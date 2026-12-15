package com.lumoren.dglabcraft.feedback;

/** Per-player observations. Identity changes include respawn and dimension changes. */
public final class GameSession {
    private Object world, player;
    private float health;
    private long tick, lastHit;
    private String environment;

    public boolean enter(Object world, Object player, float health) {
        if (world == this.world && player == this.player) return false;
        this.world = world;
        this.player = player;
        this.health = health;
        tick = 0;
        lastHit = -6;
        environment = null;
        return true;
    }

    public long tick() { return tick; }

    public float observe(float nextHealth) {
        tick++;
        float loss = health - nextHealth;
        health = nextHealth;
        if (!(loss > 0.01f) || !Float.isFinite(loss) || tick - lastHit < 6) return 0;
        lastHit = tick;
        return loss;
    }

    public void ambient(FeedbackEngine engine, float current, float maximum, double threshold,
                        double heartbeatMultiplier) {
        int trigger = Effect.threshold(maximum, threshold);
        if (!(current > 0 && current <= trigger && heartbeatMultiplier > 0 && Double.isFinite(heartbeatMultiplier))) {
            engine.cancel(Effect.Source.HEARTBEAT, "low_health");
        } else if (tick % 40 == 0) {
            engine.request(Effect.heartbeat(current, trigger, heartbeatMultiplier));
        }
    }

    /** Local block contact wins over a dimension background. Sample each block only once. */
    public void environment(FeedbackEngine engine, String dimension, boolean portal, boolean snowFeet,
                            boolean snowBody, double portalPercent, double freeze, double dimensionPercent) {
        String detail = null;
        double value = 0;
        int interval = 30;
        if (portal && portalPercent > 0) {
            detail = "portal";
            value = portalPercent;
        } else if ((snowFeet || snowBody) && freeze > 0) {
            detail = "powder_snow";
            value = (snowFeet ? 10 : 8) * freeze;
        } else if (dimension != null && dimensionPercent > 0) {
            detail = dimension;
            value = dimensionPercent;
            interval = 40;
        }
        if (environment != null && !environment.equals(detail)) engine.cancel(Effect.Source.ENVIRONMENT, environment);
        environment = detail;
        if (detail != null && tick % interval == 0) engine.request(Effect.environment(detail, value));
    }
}
