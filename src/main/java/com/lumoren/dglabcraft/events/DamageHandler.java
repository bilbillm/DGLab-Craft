package com.lumoren.dglabcraft.events;

import com.lumoren.dglabcraft.config.FeedbackSettings;
import com.lumoren.dglabcraft.feedback.DamageTypes;
import com.lumoren.dglabcraft.feedback.Effect;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Minecraft-specific source hints, scoped to the observed player and level. */
final class DamageHandler {
    private static final int EVENT_SOURCE_MAX_AGE_TICKS = 40;
    private long tickCounter;
    private String lastDamageSourceId;
    private long lastDamageSourceTick;
    private String pendingFallingBlockSource;
    private long pendingFallingBlockTick;

    void cache(String rawId) {
        String normalized = DamageTypes.normalize(rawId);
        String pending = peekPendingFallingBlockSource();
        lastDamageSourceId = pending != null && shouldOverrideWithPendingSource(normalized) ? pending : normalized;
        lastDamageSourceTick = tickCounter;
    }

    Effect sample(Player player, Minecraft mc, long tick, float loss) {
        tickCounter = tick;
        updatePendingFallingBlockSource(player, mc);
        if (loss <= 0) return null;
        String id = DamageTypes.normalize(resolveDamageSourceId(player, mc));
        lastDamageSourceId = null;
        pendingFallingBlockSource = null;
        return Effect.damage(id, loss, player.getMaxHealth(), FeedbackSettings.damageMultiplier(id));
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

        return peekPendingFallingBlockSource();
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
}
