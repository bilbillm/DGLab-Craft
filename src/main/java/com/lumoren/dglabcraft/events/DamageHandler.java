package com.lumoren.dglabcraft.events;

import com.lumoren.dglabcraft.config.DGLabConfig;
import com.lumoren.dglabcraft.network.FeedbackClient;
import com.lumoren.dglabcraft.feedback.*;
import com.lumoren.dglabcraft.util.WaveformManager;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.bus.api.SubscribeEvent;

/**
 * 伤害事件处理
 * 根据 DamageSource 获取伤害类型并映射到对应的倍率配置
 */
public class DamageHandler {

    private static final int EVENT_SOURCE_MAX_AGE_TICKS = 40;

    private int tickCounter = 0;
    private String lastDamageSourceId;
    private int lastDamageSourceTick = Integer.MIN_VALUE;
    private String pendingFallingBlockSource;
    private int pendingFallingBlockTick = Integer.MIN_VALUE;

    @SubscribeEvent
    @SuppressWarnings("deprecation")
    public void onLivingDamage(LivingDamageEvent.Post event) {
        cacheDamageSource(event);
    }

    @SuppressWarnings("deprecation")
    private void cacheDamageSource(LivingDamageEvent.Post event) {
        if (!event.getEntity().level().isClientSide()) return;

        Minecraft mc = Minecraft.getInstance();
        if (!(event.getEntity() instanceof Player)) return;
        if (mc.player == null) return;

        Player eventPlayer = (Player) event.getEntity();
        if (eventPlayer != mc.player) return;

        DamageSource source = event.getSource();
        if (source == null) return;

        String normalizedSource = normalizeDamageSourceId(source.getMsgId());
        String pendingSource = peekPendingFallingBlockSource();

        if (pendingSource != null && shouldOverrideWithPendingSource(normalizedSource)) {
            lastDamageSourceId = pendingSource;
        } else {
            lastDamageSourceId = source.getMsgId();
        }
        lastDamageSourceTick = tickCounter;
        System.out.println("[DGLabCraft] 原始伤害事件 source.getMsgId(): " + lastDamageSourceId);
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
        if (player.isFreezing()) {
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

        // NeoForge 1.21.4: ClientLevel 不再提供 getGameRules()，回退至单机服务器或使用默认值 24
        int maxCramming = 24;
        try {
            if (mc.getSingleplayerServer() != null) {
                maxCramming = mc.getSingleplayerServer().getGameRules().getInt(GameRules.RULE_MAX_ENTITY_CRAMMING);
            }
        } catch (Exception ignored) {
            // fall through to default
        }
        if (maxCramming > 0) {
            java.util.List<Entity> nearbyEntities = mc.level.getEntities(player, player.getBoundingBox().inflate(0.2D));
            if (nearbyEntities.size() >= maxCramming) {
                return "cramming";
            }
        }

        java.util.List<FallingBlockEntity> fallingBlocks = mc.level.getEntitiesOfClass(FallingBlockEntity.class, player.getBoundingBox().inflate(1.0D, 2.0D, 1.0D));
        for (FallingBlockEntity entity : fallingBlocks) {
            Block fallingBlock = entity.getBlockState().getBlock();
            if (fallingBlock == Blocks.ANVIL || fallingBlock == Blocks.CHIPPED_ANVIL || fallingBlock == Blocks.DAMAGED_ANVIL) {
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
                return DGLabConfig.CACTUS_MULTIPLIER.get();
            case "sweetberrybush":
                return DGLabConfig.SWEETBERRY_BUSH_MULTIPLIER.get();
            case "arrow":
                return DGLabConfig.ARROW_MULTIPLIER.get();
            case "trident":
                return DGLabConfig.TRIDENT_MULTIPLIER.get();
            case "stalagmite":
                return DGLabConfig.STALAGMITE_MULTIPLIER.get();

            // 钝器与撞击 (beat)
            case "fall":
                return DGLabConfig.FALL_MULTIPLIER.get();
            case "mob":
                return DGLabConfig.MOB_ATTACK_MULTIPLIER.get();
            case "player":
                return DGLabConfig.PLAYER_ATTACK_MULTIPLIER.get();
            case "flyIntoWall":
                return DGLabConfig.FLY_INTO_WALL_MULTIPLIER.get();
            case "explosion":
                return DGLabConfig.EXPLOSION_MULTIPLIER.get();
            case "fireworks":
                return DGLabConfig.FIREWORKS_MULTIPLIER.get();

            // 高温与灼烧 (burn)
            case "onFire":
                return DGLabConfig.ON_FIRE_MULTIPLIER.get();
            case "inFire":
                return DGLabConfig.IN_FIRE_MULTIPLIER.get();
            case "lava":
                return DGLabConfig.LAVA_MULTIPLIER.get();
            case "hotFloor":
                return DGLabConfig.HOT_FLOOR_MULTIPLIER.get();

            // 挤压与窒息 (compress)
            case "inWall":
                return DGLabConfig.IN_WALL_MULTIPLIER.get();
            case "cramming":
                return DGLabConfig.CRAMMING_MULTIPLIER.get();
            case "fallingBlock":
                return DGLabConfig.FALLING_BLOCK_MULTIPLIER.get();
            case "anvil":
                return DGLabConfig.ANVIL_MULTIPLIER.get();

            // 环境与缺氧 (drown)
            case "drown":
                return DGLabConfig.DROWN_MULTIPLIER.get();
            case "freeze":
                return DGLabConfig.FREEZE_MULTIPLIER.get();

            // 魔法与毒素 (tide)
            case "magic":
                return DGLabConfig.MAGIC_MULTIPLIER.get();
            case "wither":
                return DGLabConfig.WITHER_MULTIPLIER.get();
            case "dragonBreath":
                return DGLabConfig.DRAGON_BREATH_MULTIPLIER.get();
            case "starve":
                return DGLabConfig.STARVE_MULTIPLIER.get();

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
        game.ambient(engine, player.getHealth(), maximum, DGLabConfig.HEARTBEAT_THRESHOLD.get(), DGLabConfig.HEARTBEAT_MULTIPLIER.get());
        if (game.tick() % 10 != 0) return;
        boolean nether = mc.level.dimension().equals(net.minecraft.world.level.Level.NETHER);
        boolean end = mc.level.dimension().equals(net.minecraft.world.level.Level.END);
        Object feet = mc.level.getBlockState(player.blockPosition().below()).getBlock();
        Object body = mc.level.getBlockState(player.blockPosition()).getBlock();
        boolean portal = feet == Blocks.NETHER_PORTAL || body == Blocks.NETHER_PORTAL;
        boolean coldFeet = feet == Blocks.POWDER_SNOW, coldBody = body == Blocks.POWDER_SNOW;
        game.environment(engine, nether ? "nether" : end ? "end" : null, portal, coldFeet, coldBody,
                DGLabConfig.PORTAL_MULTIPLIER.get(), DGLabConfig.FREEZE_MULTIPLIER.get(),
                nether ? DGLabConfig.NETHER_MULTIPLIER.get() : DGLabConfig.END_MULTIPLIER.get());
    }
}
