package com.lumoren.dglabcraft.events;
import com.lumoren.dglabcraft.config.ModConfig;
import com.lumoren.dglabcraft.network.FeedbackClient;
import com.lumoren.dglabcraft.feedback.*;
import com.lumoren.dglabcraft.util.WaveformManager;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.init.Blocks;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;

public class DamageHandler {
    private volatile SourceHint sourceHint;
    private float previousFallDistance;
    private static final class SourceHint {
        final String id; final long at;
        SourceHint(String id) { this.id = id; this.at = System.nanoTime(); }
    }
    @SubscribeEvent public void cacheSource(LivingDamageEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!(event.getEntityLiving() instanceof EntityPlayer) || mc.player == null) return;
        if (event.getEntityLiving() != mc.player) return;
        DamageSource source = event.getSource();
        if (source != null) sourceHint = new SourceHint(source.getDamageType());
    }

    private String inferSource(EntityPlayer player, Minecraft mc) {
        int x = (int) Math.floor(player.posX), y = (int) Math.floor(player.posY), z = (int) Math.floor(player.posZ);
        net.minecraft.block.Block block = mc.world.getBlockState(new net.minecraft.util.math.BlockPos(x, y, z)).getBlock();
        if (block == Blocks.CACTUS) return "cactus";
        if (player.isInLava()) return "lava";
        if (block == Blocks.FIRE) return "inFire";
        if (player.isBurning()) return "onFire";
        if (player.getAir() <= 0) return "drown";
        if (player.isEntityInsideOpaqueBlock()) return "inWall";
        if (player.isPotionActive(net.minecraft.init.MobEffects.POISON)) return "magic";
        if (player.isPotionActive(net.minecraft.init.MobEffects.WITHER)) return "wither";
        if (player.getFoodStats().getFoodLevel() == 0) return "starve";
        if (previousFallDistance > 3 || player.fallDistance > 3) return "fall";
        return "mob";
    }

    private static String normalizeDamageType(String type) {
        if (type == null) {
            return "default";
        }
        return type.replace(".", "").replace("_", "").toLowerCase();
    }

    private double getMultiplierForDamage(String msgId) {
        if ("cactus".equals(msgId)) return ModConfig.CACTUS_MULTIPLIER.get();
        if ("arrow".equals(msgId)) return ModConfig.ARROW_MULTIPLIER.get();
        if ("fall".equals(msgId)) return ModConfig.FALL_MULTIPLIER.get();
        if ("mob".equals(msgId)) return ModConfig.MOB_ATTACK_MULTIPLIER.get();
        if ("player".equals(msgId)) return ModConfig.PLAYER_ATTACK_MULTIPLIER.get();
        if ("flyintowall".equals(msgId)) return ModConfig.FLY_INTO_WALL_MULTIPLIER.get();
        if ("explosion".equals(msgId) || "explosionplayer".equals(msgId)) return ModConfig.EXPLOSION_MULTIPLIER.get();
        if ("fireworks".equals(msgId)) return ModConfig.FIREWORKS_MULTIPLIER.get();
        if ("onfire".equals(msgId)) return ModConfig.ON_FIRE_MULTIPLIER.get();
        if ("infire".equals(msgId)) return ModConfig.IN_FIRE_MULTIPLIER.get();
        if ("lava".equals(msgId)) return ModConfig.LAVA_MULTIPLIER.get();
        if ("hotfloor".equals(msgId)) return ModConfig.HOT_FLOOR_MULTIPLIER.get();
        if ("inwall".equals(msgId)) return ModConfig.IN_WALL_MULTIPLIER.get();
        if ("cramming".equals(msgId)) return ModConfig.CRAMMING_MULTIPLIER.get();
        if ("fallingblock".equals(msgId)) return ModConfig.FALLING_BLOCK_MULTIPLIER.get();
        if ("anvil".equals(msgId)) return ModConfig.ANVIL_MULTIPLIER.get();
        if ("drown".equals(msgId)) return ModConfig.DROWN_MULTIPLIER.get();
        if ("magic".equals(msgId) || "indirectmagic".equals(msgId)) return ModConfig.MAGIC_MULTIPLIER.get();
        if ("wither".equals(msgId)) return ModConfig.WITHER_MULTIPLIER.get();
        if ("dragonbreath".equals(msgId)) return ModConfig.DRAGON_BREATH_MULTIPLIER.get();
        if ("starve".equals(msgId)) return ModConfig.STARVE_MULTIPLIER.get();
        return 1.0D;
    }

    private final GameSession game = new GameSession();
    private Object pairing;
    private static float maximum = 20;
    public static float getCurrentMaxHealth() { return maximum; }

    private void resetHints() {
        sourceHint = null; previousFallDistance = 0;
    }

    /** Called once at END_CLIENT_TICK, including ticks without a world. */
    public void sample(Minecraft mc) {
        FeedbackClient client = FeedbackClient.getInstance();
        FeedbackEngine engine = client.advance();
        com.lumoren.dglabcraft.network.DeviceLink.Snapshot link = client.observed();
        EntityPlayer player = mc.player;
        if (player == null || mc.world == null || !player.isEntityAlive() || mc.isGamePaused() || player.getHealth() <= 0
                || !link.connected() || (link.limits().a == 0 && link.limits().b == 0)) {
            if (pairing != null) client.endWorld();
            pairing = null;
            game.enter(null, null, 0);
            resetHints();
            return;
        }
        if (pairing != link.session()) game.enter(null, null, 0);
        pairing = link.session();
        if (game.enter(mc.world, player, player.getHealth())) {
            client.endWorld();
            resetHints();
        }
        maximum = player.getMaxHealth();
        float loss = game.observe(player.getHealth());
        if (loss > 0) {
            SourceHint hint = sourceHint;
            String raw = hint != null && System.nanoTime() - hint.at < 2000000000L ? hint.id : inferSource(player, mc);
            sourceHint = null;
            String id = DamageTypes.normalize(normalizeDamageType(raw));
            engine.request(Effect.damage(id, loss, player.getMaxHealth(), getMultiplierForDamage(id)));
        }
        previousFallDistance = player.fallDistance;
        game.ambient(engine, player.getHealth(), maximum, ModConfig.HEARTBEAT_THRESHOLD.get(), ModConfig.HEARTBEAT_MULTIPLIER.get());
        if (game.tick() % 10 != 0) return;
        boolean nether = player.dimension == -1;
        boolean end = player.dimension == 1;
        boolean portal = mc.world.getBlockState(player.getPosition()).getBlock() == Blocks.PORTAL;
        boolean coldFeet = false, coldBody = false;
        game.environment(engine, nether ? "nether" : end ? "end" : null, portal, coldFeet, coldBody,
                ModConfig.PORTAL_MULTIPLIER.get(), ModConfig.FREEZE_MULTIPLIER.get(),
                nether ? ModConfig.NETHER_MULTIPLIER.get() : ModConfig.END_MULTIPLIER.get());
    }
}
