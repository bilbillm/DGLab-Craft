package com.lumoren.dglabcraft.config;

import com.lumoren.dglabcraft.feedback.DamageTypes;
import net.minecraftforge.common.ForgeConfigSpec.ConfigValue;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import static com.lumoren.dglabcraft.config.ModConfig.*;

/** A single index for damage lookup, setting order, units and reset. Retains existing TOML paths. */
public final class FeedbackSettings {
    private FeedbackSettings() {}

    public record Setting(String label, ConfigValue<Double> value) {
        public String source() { return DamageTypes.normalize(value.getPath().get(value.getPath().size() - 1)); }
    }

    public record Group(String name, List<Setting> entries) {
        public boolean percent() { return name.equals("environment"); }
    }

    public static final List<Group> GROUPS = List.of(
        new Group("fast_pinch", List.of(
            new Setting("cactus", CACTUS_MULTIPLIER),
            new Setting("sweetberry_bush", SWEETBERRY_BUSH_MULTIPLIER),
            new Setting("arrow", ARROW_MULTIPLIER),
            new Setting("trident", TRIDENT_MULTIPLIER),
            new Setting("stalagmite", STALAGMITE_MULTIPLIER))),
        new Group("beat", List.of(
            new Setting("fall", FALL_MULTIPLIER),
            new Setting("mob_attack", MOB_ATTACK_MULTIPLIER),
            new Setting("player_attack", PLAYER_ATTACK_MULTIPLIER),
            new Setting("fly_into_wall", FLY_INTO_WALL_MULTIPLIER),
            new Setting("explosion", EXPLOSION_MULTIPLIER),
            new Setting("fireworks", FIREWORKS_MULTIPLIER))),
        new Group("burn", List.of(
            new Setting("on_fire", ON_FIRE_MULTIPLIER),
            new Setting("in_fire", IN_FIRE_MULTIPLIER),
            new Setting("lava", LAVA_MULTIPLIER),
            new Setting("hot_floor", HOT_FLOOR_MULTIPLIER))),
        new Group("compress", List.of(
            new Setting("in_wall", IN_WALL_MULTIPLIER),
            new Setting("cramming", CRAMMING_MULTIPLIER),
            new Setting("falling_block", FALLING_BLOCK_MULTIPLIER),
            new Setting("anvil", ANVIL_MULTIPLIER))),
        new Group("drown_tide", List.of(
            new Setting("drown", DROWN_MULTIPLIER),
            new Setting("freeze", FREEZE_MULTIPLIER),
            new Setting("magic", MAGIC_MULTIPLIER),
            new Setting("wither", WITHER_MULTIPLIER),
            new Setting("dragon_breath", DRAGON_BREATH_MULTIPLIER),
            new Setting("starve", STARVE_MULTIPLIER))),
        new Group("environment", List.of(
            new Setting("nether", NETHER_MULTIPLIER),
            new Setting("end", END_MULTIPLIER),
            new Setting("portal", PORTAL_MULTIPLIER)))
    );

    private static final Map<String, Setting> DAMAGE = GROUPS.stream().filter(group -> !group.percent())
            .flatMap(group -> group.entries().stream())
            .collect(Collectors.toUnmodifiableMap(Setting::source, Function.identity()));

    public static double damageMultiplier(String source) {
        Setting setting = DAMAGE.get(source);
        return setting == null ? 1.0 : setting.value().get();
    }

    public static void reset() {
        MAX_INTENSITY_PERCENTAGE.set(MAX_INTENSITY_PERCENTAGE.getDefault());
        SYNC_CHANNELS.set(SYNC_CHANNELS.getDefault());
        HEARTBEAT_THRESHOLD.set(HEARTBEAT_THRESHOLD.getDefault());
        HEARTBEAT_MULTIPLIER.set(HEARTBEAT_MULTIPLIER.getDefault());
        BUFF_MULTIPLIER.set(BUFF_MULTIPLIER.getDefault());
        for (Group group : GROUPS) {
            for (Setting setting : group.entries()) setting.value().set(setting.value().getDefault());
        }
    }
}
