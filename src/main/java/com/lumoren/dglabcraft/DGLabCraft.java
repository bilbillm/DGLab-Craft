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
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@Mod(DGLabCraft.MODID)
public class DGLabCraft
{
    private final DamageHandler damage = new DamageHandler();
    public static final String MODID = "dglabcraft";
    static final String CONFIG_FILE = MODID + "-common.toml";

    public DGLabCraft(IEventBus modEventBus, ModContainer modContainer)
    {
        // FML 12 replaces COMMON with LOCAL. Keep the existing settings file.
        modContainer.registerConfig(ModConfig.Type.LOCAL, DGLabConfig.SPEC, CONFIG_FILE);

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
        if (ClientModEvents.OPEN_SETTINGS_KEY.get().consumeClick()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.gui.screen() == null) {
                mc.gui.setScreen(FeedbackClient.getInstance().connection().connected() ? new MainScreen() : new ConnectionScreen(null));
            }
        }
    }
}
