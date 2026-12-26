package com.lumoren.dglabcraft;

import com.lumoren.dglabcraft.config.DGLabConfig;
import com.lumoren.dglabcraft.events.DamageHandler;
import com.lumoren.dglabcraft.gui.DGLabCraftHUD;
import com.lumoren.dglabcraft.gui.MainScreen;
import com.lumoren.dglabcraft.network.FeedbackClient;
import com.lumoren.dglabcraft.gui.ConnectionScreen;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(DGLabCraft.MODID)
public class DGLabCraft
{
    private final DamageHandler damage = new DamageHandler();
    public static final String MODID = "dglabcraft";

    // Earlier Forge builds instantiate @Mod classes with getDeclaredConstructor().
    public DGLabCraft()
    {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, DGLabConfig.SPEC);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            DGLabCraftHUD.register(FMLJavaModLoadingContext.get().getModEventBus(), MinecraftForge.EVENT_BUS);
        }
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(damage);
    }

    /**
     * 输入处理 - 每 tick 检查按键
     */
    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent.Post event) {
        damage.sample(Minecraft.getInstance());
        KeyBindingDiagnostics.check(Minecraft.getInstance(), ClientModEvents.OPEN_SETTINGS_KEY.get());
        if (ClientModEvents.OPEN_SETTINGS_KEY.get().consumeClick()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen == null) {
                mc.setScreen(FeedbackClient.getInstance().connection().connected() ? new MainScreen() : new ConnectionScreen(null));
            }
        }
    }
}
