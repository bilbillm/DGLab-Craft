package com.lumoren.dglabcraft;

import com.lumoren.dglabcraft.config.DGLabConfig;
import com.lumoren.dglabcraft.events.DamageHandler;
import com.lumoren.dglabcraft.gui.MainScreen;
import com.lumoren.dglabcraft.network.FeedbackClient;
import com.lumoren.dglabcraft.gui.ConnectionScreen;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@Mod(DGLabCraft.MODID)
public class DGLabCraft
{
    private final DamageHandler damage = new DamageHandler();
    public static final String MODID = "dglabcraft";

    public DGLabCraft(IEventBus modEventBus, ModContainer modContainer)
    {
        // 注册通用设置

        // 注册 NeoForge 配置
        modContainer.registerConfig(ModConfig.Type.COMMON, DGLabConfig.SPEC);

        // 注册事件总线
        NeoForge.EVENT_BUS.register(this);
        NeoForge.EVENT_BUS.register(damage);
    }



    /**
     * 输入处理 - 每 tick 检查按键
     */
    @SubscribeEvent
    public void onClientTick(ClientTickEvent.Post event) {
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
