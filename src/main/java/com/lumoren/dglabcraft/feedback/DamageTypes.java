package com.lumoren.dglabcraft.feedback;

import java.util.Locale;

public final class DamageTypes {
    private DamageTypes() {}

    public static String normalize(String rawId) {
        if (rawId == null || rawId.isEmpty()) {
            return "mob";
        }

        String lower = rawId.trim().toLowerCase(Locale.ROOT);
        int suffix = lower.indexOf('.');
        if (suffix >= 0) lower = lower.substring(0, suffix);
        switch (lower) {
            case "sweetberry_bush": case "sweet_berry_bush": return "sweetberrybush";
            case "hot_floor": return "hotFloor";
            case "in_wall": return "inWall";
            case "falling_block": return "fallingBlock";
            case "dragon_breath": return "dragonBreath";
            case "fly_into_wall": return "flyIntoWall";
            case "mob_attack": case "mobattack": return "mob";
            case "player_attack": case "playerattack": return "player";
            case "indirect_magic": case "indirectmagic": return "magic";
            case "on_fire": case "onfire": return "onFire";
            case "in_fire": case "infire": return "inFire";
            case "hotfloor": return "hotFloor";
            case "inwall": return "inWall";
            case "fallingblock": return "fallingBlock";
            case "dragonbreath": return "dragonBreath";
            case "flyintowall": return "flyIntoWall";
            default: return lower;
        }
    }

    public static String waveform(String id) {
        if (id == null || id.trim().isEmpty()) return "default";
        switch (normalize(id)) {
            case "cactus": case "sweetberrybush": case "arrow": case "trident": case "stalagmite":
                return "fast_pinch";
            case "fall": case "mob": case "player": case "flyIntoWall": case "explosion": case "fireworks":
                return "beat";
            case "onFire": case "inFire": case "lava": case "hotFloor":
                return "burn";
            case "inWall": case "cramming": case "fallingBlock": case "anvil":
                return "compress";
            case "drown": case "drowning": case "freeze":
                return "drown";
            case "magic": case "wither": case "dragonBreath": case "starve":
                return "tide";
            default: return "default";
        }
    }
}
