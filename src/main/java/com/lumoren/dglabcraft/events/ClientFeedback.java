package com.lumoren.dglabcraft.events;

import com.lumoren.dglabcraft.ClientModEvents;
import com.lumoren.dglabcraft.DGLabCraft;
import com.lumoren.dglabcraft.config.ModConfig;
import com.lumoren.dglabcraft.feedback.GameSession;
import com.lumoren.dglabcraft.gui.ConnectionScreen;
import com.lumoren.dglabcraft.gui.MainScreen;
import com.lumoren.dglabcraft.network.FeedbackClient;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.GameShuttingDownEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DGLabCraft.MODID, value = Dist.CLIENT)
public final class ClientFeedback {
    private static final FeedbackClient client = FeedbackClient.getInstance();
    private static final GameSession game = new GameSession();
    private static DamageHandler hints;
    private static Object session;

    @SubscribeEvent
    public static void damage(LivingDamageEvent event) {
        if (!event.getEntity().level().isClientSide()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.isSameThread() && hints != null && event.getEntity() == mc.player && event.getSource() != null) {
            hints.cache(event.getSource().getMsgId());
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        var key = ClientModEvents.OPEN_SETTINGS_KEY.get();
        while (key.consumeClick()) {
            if (mc.screen == null && mc.player != null) {
                mc.setScreen(client.connection().connected() ? new MainScreen() : new ConnectionScreen(null));
            }
        }
        var engine = client.advance();
        var player = mc.player;
        var level = mc.level;
        var link = client.observed();
        if (player == null || level == null || !player.isAlive() || player.getHealth() <= 0 || mc.isPaused()
                || !link.connected() || (link.limits().a == 0 && link.limits().b == 0)) {
            reset();
            return;
        }
        if (session != link.session()) reset();
        session = link.session();
        if (game.enter(level, player, player.getHealth())) {
            client.endWorld();
            hints = new DamageHandler();
        }
        float loss = game.observe(player.getHealth());
        engine.request(hints.sample(player, mc, game.tick(), loss));
        game.ambient(engine, player.getHealth(), player.getMaxHealth(),
                ModConfig.HEARTBEAT_THRESHOLD.get(), ModConfig.HEARTBEAT_MULTIPLIER.get());
        if (game.tick() % 10 != 0) return;

        var pos = player.blockPosition();
        var feet = level.getBlockState(pos.below());
        var body = level.getBlockState(pos);
        boolean nether = level.dimension().equals(Level.NETHER);
        boolean end = level.dimension().equals(Level.END);
        game.environment(engine, nether ? "nether" : end ? "end" : null,
                feet.is(Blocks.NETHER_PORTAL) || body.is(Blocks.NETHER_PORTAL),
                feet.is(Blocks.POWDER_SNOW), body.is(Blocks.POWDER_SNOW),
                ModConfig.PORTAL_MULTIPLIER.get(), ModConfig.FREEZE_MULTIPLIER.get(),
                nether ? ModConfig.NETHER_MULTIPLIER.get() : ModConfig.END_MULTIPLIER.get());
    }

    private static void reset() {
        if (session == null) return;
        client.endWorld();
        game.enter(null, null, 0);
        hints = null;
        session = null;
    }

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { reset(); }
    @SubscribeEvent public static void shutdown(GameShuttingDownEvent event) { client.stop(); }
}
