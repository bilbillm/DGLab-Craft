package com.lumoren.dglabcraft.events;

import com.lumoren.dglabcraft.config.ModConfig;
import com.lumoren.dglabcraft.network.FeedbackClient;
import com.lumoren.dglabcraft.feedback.*;
import com.lumoren.dglabcraft.util.WaveformManager;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 伤害事件处理
 * 主检测: 客户端血量差轮询 (单人/联机均有效)
 * 来源识别: LivingDamageEvent 缓存 + 位置启发式兜底
 */
public class DamageHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger("DGLabCraft-DamageHandler");
    private static final int EVENT_SOURCE_MAX_AGE_TICKS = 40;

    private int tickCounter = 0;
    private String lastDamageSourceId;
    private int lastDamageSourceTick = Integer.MIN_VALUE;
    private String pendingFallingBlockSource;
    private int pendingFallingBlockTick = Integer.MIN_VALUE;

    public void onClientTick(Minecraft mc) {
        if (mc.player == null || mc.level == null) return;

        tickCounter++;
        updatePendingFallingBlockSource(mc.player, mc);

        Player player = mc.player;
        float currentHealth = player.getHealth();

        if (lastHealth < 0.0f) {
            lastHealth = currentHealth;
            return;
        }

        float healthDelta = lastHealth - currentHealth;
        lastHealth = currentHealth;

        if (healthDelta <= MIN_DAMAGE_DELTA) {
            expireStaleDamageSource();
            return;
        }

        if (tickCounter - lastDamageTriggerTick < DAMAGE_DEBOUNCE_TICKS) {
            expireStaleDamageSource();
            return;
        }

        lastDamageTriggerTick = tickCounter;
        triggerDamageFeedback(player, healthDelta, mc);
    }

    /**
     * LivingDamageEvent 在逻辑服务端触发 (单人/局域网主机有效),
     * 仅用于缓存伤害来源以提升波形分类准确度
     */
    @SubscribeEvent
    public void onLivingDamage(LivingDamageEvent event) {
        if (!(event.getEntityLiving() instanceof Player)) {
            return;
        }
        cacheDamageSource((Player) event.getEntityLiving(), event.getSource());
    }

    public void cacheDamageSource(Player player, DamageSource source) {
        if (player == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (!player.getUUID().equals(mc.player.getUUID())) return;
        if (source == null) return;

        String normalizedSource = normalizeDamageSourceId(source.getMsgId());
        String pendingSource = peekPendingFallingBlockSource();

        if (pendingSource != null && shouldOverrideWithPendingSource(normalizedSource)) {
            lastDamageSourceId = pendingSource;
        } else {
            lastDamageSourceId = source.getMsgId();
        }
        lastDamageSourceTick = tickCounter;
        LOGGER.debug("原始伤害事件 source.getMsgId(): {}", lastDamageSourceId);
    }

    private String resolveDamageSourceId(Player player, Minecraft mc) {
        String cachedSource = peekRecentDamageSource();
        if (cachedSource != null && !cachedSource.isEmpty()) {
            return cachedSource;
        }

        if (player.isInLava()) {
            return "lava";
        }
        if (isOnHotFloor(player, mc)) {
            return "hotFloor";
        }
        if (player.isOnFire()) {
            return "onFire";
        }
        if (player.getTicksFrozen() > 0) {
            return "freeze";
        }
        if (player.getAirSupply() <= 0) {
            return "drown";
        }
        String positionalOrEntitySource = getPositionalOrEntityDamageSource(player, mc);
        if (positionalOrEntitySource != null) {
            return positionalOrEntitySource;
        }
        if (player.hasEffect(MobEffects.WITHER)) {
            return "wither";
        }
        if (player.getFoodData().getFoodLevel() <= 0) {
            return "starve";
        }
        if (player.hasEffect(MobEffects.POISON) || player.hasEffect(MobEffects.HARM)) {
            return "magic";
        }
        if (player.fallDistance > 3.0f) {
            return "fall";
        }

        String blockDamageSource = getTouchingBlockDamageSource(player, mc);
        if (blockDamageSource != null) {
            return blockDamageSource;
        }

        return "mob";
    }

    // package-private for testing
    String normalizeDamageSourceId(String rawId) { return DamageTypes.normalize(rawId); }

    private String peekRecentDamageSource() {
        if (lastDamageSourceId == null) {
            return null;
        }
        if (tickCounter - lastDamageSourceTick > EVENT_SOURCE_MAX_AGE_TICKS) {
            lastDamageSourceId = null;
            return null;
        }

        return lastDamageSourceId;
    }

    private void expireStaleDamageSource() {
        if (lastDamageSourceId != null && tickCounter - lastDamageSourceTick > EVENT_SOURCE_MAX_AGE_TICKS) {
            lastDamageSourceId = null;
        }

        if (pendingFallingBlockSource != null && tickCounter - pendingFallingBlockTick > EVENT_SOURCE_MAX_AGE_TICKS) {
            pendingFallingBlockSource = null;
        }
    }

    private String getTouchingBlockDamageSource(Player player, Minecraft mc) {
        if (mc.level == null) {
            return null;
        }

        BlockPos pos = player.blockPosition();
        Block blockAtFeet = mc.level.getBlockState(pos.below()).getBlock();
        Block blockAtBody = mc.level.getBlockState(pos).getBlock();
        Block blockAtHead = mc.level.getBlockState(pos.above()).getBlock();

        if (blockAtFeet == Blocks.CACTUS || blockAtBody == Blocks.CACTUS || blockAtHead == Blocks.CACTUS) {
            return "cactus";
        }
        if (blockAtFeet == Blocks.SWEET_BERRY_BUSH || blockAtBody == Blocks.SWEET_BERRY_BUSH || blockAtHead == Blocks.SWEET_BERRY_BUSH) {
            return "sweetberrybush";
        }

        for (Direction direction : Direction.Plane.HORIZONTAL) {
            Block adjacentBlock = mc.level.getBlockState(pos.relative(direction)).getBlock();
            Block adjacentUpperBlock = mc.level.getBlockState(pos.above().relative(direction)).getBlock();
            if (adjacentBlock == Blocks.CACTUS || adjacentUpperBlock == Blocks.CACTUS) {
                return "cactus";
            }
            if (adjacentBlock == Blocks.SWEET_BERRY_BUSH || adjacentUpperBlock == Blocks.SWEET_BERRY_BUSH) {
                return "sweetberrybush";
            }
        }

        return null;
    }

    private String getPositionalOrEntityDamageSource(Player player, Minecraft mc) {
        if (mc.level == null) {
            return null;
        }

        BlockPos pos = player.blockPosition();
        Block blockAtFeet = mc.level.getBlockState(pos.below()).getBlock();
        Block blockAtBody = mc.level.getBlockState(pos).getBlock();

        if (blockAtFeet == Blocks.POINTED_DRIPSTONE || blockAtBody == Blocks.POINTED_DRIPSTONE) {
            return "stalagmite";
        }

        if (player.isInWall()) {
            return "inWall";
        }

        int maxCramming = mc.level.getGameRules().getInt(GameRules.RULE_MAX_ENTITY_CRAMMING);
        if (maxCramming > 0) {
            java.util.List<Entity> nearbyEntities = mc.level.getEntities(player, player.getBoundingBox().inflate(0.2D));
            if (nearbyEntities.size() >= maxCramming) {
                return "cramming";
            }
        }

        java.util.List<FallingBlockEntity> fallingBlocks = mc.level.getEntitiesOfClass(FallingBlockEntity.class, player.getBoundingBox().inflate(1.0D, 2.0D, 1.0D));
        for (FallingBlockEntity entity : fallingBlocks) {
            Block fallingBlock = entity.getBlockState().getBlock();
            if (isAnvilBlock(fallingBlock)) {
                return "anvil";
            }
            return "fallingBlock";
        }

        return null;
    }

    private void updatePendingFallingBlockSource(Player player, Minecraft mc) {
        if (mc.level == null) {
            return;
        }

        java.util.List<FallingBlockEntity> fallingBlocks = mc.level.getEntitiesOfClass(FallingBlockEntity.class, player.getBoundingBox().inflate(1.0D, 2.0D, 1.0D));
        for (FallingBlockEntity entity : fallingBlocks) {
            Block fallingBlock = entity.getBlockState().getBlock();
            pendingFallingBlockSource = isAnvilBlock(fallingBlock) ? "anvil" : "fallingBlock";
            pendingFallingBlockTick = tickCounter;
            return;
        }
    }

    private String peekPendingFallingBlockSource() {
        if (pendingFallingBlockSource == null) {
            return null;
        }
        if (tickCounter - pendingFallingBlockTick > EVENT_SOURCE_MAX_AGE_TICKS) {
            pendingFallingBlockSource = null;
            return null;
        }
        return pendingFallingBlockSource;
    }

    private boolean shouldOverrideWithPendingSource(String normalizedSource) {
        return normalizedSource == null
                || normalizedSource.isEmpty()
                || "mob".equals(normalizedSource)
                || "player".equals(normalizedSource)
                || "fallingBlock".equals(normalizedSource)
                || "anvil".equals(normalizedSource);
    }

    private boolean isAnvilBlock(Block block) {
        return block == Blocks.ANVIL || block == Blocks.CHIPPED_ANVIL || block == Blocks.DAMAGED_ANVIL;
    }

    private boolean isOnHotFloor(Player player, Minecraft mc) {
        if (mc.level == null) {
            return false;
        }

        BlockPos pos = player.blockPosition();
        Block blockAtFeet = mc.level.getBlockState(pos.below()).getBlock();
        return blockAtFeet == Blocks.MAGMA_BLOCK;
    }

    /**
     * 根据伤害来源 ID 获取对应的倍率配置
     */
    private double getMultiplierForDamage(String msgId) {
        msgId = normalizeDamageSourceId(msgId);

        switch (msgId) {
            // 锐器与穿刺 (fast_pinch)
            case "cactus":
                return ModConfig.CACTUS_MULTIPLIER.get();
            case "sweetberrybush":
                return ModConfig.SWEETBERRY_BUSH_MULTIPLIER.get();
            case "arrow":
                return ModConfig.ARROW_MULTIPLIER.get();
            case "trident":
                return ModConfig.TRIDENT_MULTIPLIER.get();
            case "stalagmite":
                return ModConfig.STALAGMITE_MULTIPLIER.get();

            // 钝器与撞击 (beat)
            case "fall":
                return ModConfig.FALL_MULTIPLIER.get();
            case "mob":
                return ModConfig.MOB_ATTACK_MULTIPLIER.get();
            case "player":
                return ModConfig.PLAYER_ATTACK_MULTIPLIER.get();
            case "flyIntoWall":
                return ModConfig.FLY_INTO_WALL_MULTIPLIER.get();
            case "explosion":
                return ModConfig.EXPLOSION_MULTIPLIER.get();
            case "fireworks":
                return ModConfig.FIREWORKS_MULTIPLIER.get();

            // 高温与灼烧 (burn)
            case "onFire":
                return ModConfig.ON_FIRE_MULTIPLIER.get();
            case "inFire":
                return ModConfig.IN_FIRE_MULTIPLIER.get();
            case "lava":
                return ModConfig.LAVA_MULTIPLIER.get();
            case "hotFloor":
                return ModConfig.HOT_FLOOR_MULTIPLIER.get();

            // 挤压与窒息 (compress)
            case "inWall":
                return ModConfig.IN_WALL_MULTIPLIER.get();
            case "cramming":
                return ModConfig.CRAMMING_MULTIPLIER.get();
            case "fallingBlock":
                return ModConfig.FALLING_BLOCK_MULTIPLIER.get();
            case "anvil":
                return ModConfig.ANVIL_MULTIPLIER.get();

            // 环境与缺氧 (drown)
            case "drown":
                return ModConfig.DROWN_MULTIPLIER.get();
            case "freeze":
                return ModConfig.FREEZE_MULTIPLIER.get();

            // 魔法与毒素 (tide)
            case "magic":
                return ModConfig.MAGIC_MULTIPLIER.get();
            case "wither":
                return ModConfig.WITHER_MULTIPLIER.get();
            case "dragonBreath":
                return ModConfig.DRAGON_BREATH_MULTIPLIER.get();
            case "starve":
                return ModConfig.STARVE_MULTIPLIER.get();

            default:
                return 1.0;
        }
    }
    private final GameSession game = new GameSession();
    private Object pairing;
    private static float maximum = 20;
    public static float getCurrentMaxHealth() { return maximum; }

    private void resetHints() {
        lastDamageSourceId = null; pendingFallingBlockSource = null; tickCounter = 0;
    }

    /** Called once at END_CLIENT_TICK, including ticks without a world. */
    public void sample(Minecraft mc) {
        FeedbackClient client = FeedbackClient.getInstance();
        FeedbackEngine engine = client.advance();
        com.lumoren.dglabcraft.network.DeviceLink.Snapshot link = client.observed();
        Player player = mc.player;
        if (player == null || mc.level == null || !player.isAlive() || mc.isPaused() || player.getHealth() <= 0
                || !link.connected() || (link.limits().a == 0 && link.limits().b == 0)) {
            if (pairing != null) client.endWorld();
            pairing = null;
            game.enter(null, null, 0);
            resetHints();
            return;
        }
        if (pairing != link.session()) game.enter(null, null, 0);
        pairing = link.session();
        if (game.enter(mc.level, player, player.getHealth())) {
            client.endWorld();
            resetHints();
        }
        maximum = player.getMaxHealth();
        float loss = game.observe(player.getHealth());
        tickCounter = (int) game.tick();
        updatePendingFallingBlockSource(player, mc);
        if (loss > 0) {
            String id = DamageTypes.normalize(resolveDamageSourceId(player, mc));
            lastDamageSourceId = null;
            pendingFallingBlockSource = null;
            engine.request(Effect.damage(id, loss, player.getMaxHealth(), getMultiplierForDamage(id)));
        }
        game.ambient(engine, player.getHealth(), maximum, ModConfig.HEARTBEAT_THRESHOLD.get(), ModConfig.HEARTBEAT_MULTIPLIER.get());
        if (game.tick() % 10 != 0) return;
        boolean nether = mc.level.dimension().equals(net.minecraft.world.level.Level.NETHER);
        boolean end = mc.level.dimension().equals(net.minecraft.world.level.Level.END);
        Object feet = mc.level.getBlockState(player.blockPosition().below()).getBlock();
        Object body = mc.level.getBlockState(player.blockPosition()).getBlock();
        boolean portal = feet == Blocks.NETHER_PORTAL || body == Blocks.NETHER_PORTAL;
        boolean coldFeet = feet == Blocks.POWDER_SNOW, coldBody = body == Blocks.POWDER_SNOW;
        game.environment(engine, nether ? "nether" : end ? "end" : null, portal, coldFeet, coldBody,
                ModConfig.PORTAL_MULTIPLIER.get(), ModConfig.FREEZE_MULTIPLIER.get(),
                nether ? ModConfig.NETHER_MULTIPLIER.get() : ModConfig.END_MULTIPLIER.get());
    }
}
