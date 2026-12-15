package com.lumoren.dglabcraft;

import com.lumoren.dglabcraft.config.ModConfig;
import com.lumoren.dglabcraft.events.DamageHandler;
import com.lumoren.dglabcraft.gui.MainScreen;
import com.lumoren.dglabcraft.network.FeedbackClient;
import com.lumoren.dglabcraft.gui.ConnectionScreen;
import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.ModLoadingContext;

@Mod(DGLabCraft.MODID)
public class DGLabCraft
{
    private final DamageHandler damage = new DamageHandler();
    public static final String MODID = "dglabcraft";

    public DGLabCraft()
    {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        // 注册通用设置

        // 注册 Forge 配置
        ModLoadingContext.get().registerConfig(net.minecraftforge.fml.config.ModConfig.Type.COMMON,
            com.lumoren.dglabcraft.config.ModConfig.SPEC);

        // 注册事件总线
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(damage);
    }



    /**
     * 输入处理 - 每 tick 检查按键
     */
    @SubscribeEvent
    public void onClientTick(net.minecraftforge.event.TickEvent.ClientTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END) return;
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
