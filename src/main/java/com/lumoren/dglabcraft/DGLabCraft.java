package com.lumoren.dglabcraft;

import com.lumoren.dglabcraft.config.ModConfig;
import com.lumoren.dglabcraft.events.DamageHandler;
import com.lumoren.dglabcraft.gui.DGLabCraftHUD;
import com.lumoren.dglabcraft.gui.MainScreen;
import com.lumoren.dglabcraft.network.FeedbackClient;
import com.lumoren.dglabcraft.gui.ConnectionScreen;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;

@Mod(modid = DGLabCraft.MODID, name = DGLabCraft.NAME, version = DGLabCraft.VERSION, acceptableRemoteVersions = "*")
public class DGLabCraft {
    private final DamageHandler damage = new DamageHandler();
    public static final String MODID = "dglabcraft";
    public static final String NAME = "DGLab Craft";
    public static final String VERSION = "1.2.0";

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        if (event.getSide() != Side.CLIENT) {
            return;
        }
        ModConfig.init(event.getSuggestedConfigurationFile());
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        if (event.getSide() != Side.CLIENT) {
            return;
        }
        ClientModEvents.registerKeyBindings();
        FMLCommonHandler.instance().bus().register(this);
        MinecraftForge.EVENT_BUS.register(damage);
        MinecraftForge.EVENT_BUS.register(new DGLabCraftHUD());
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        damage.sample(Minecraft.getMinecraft());
        KeyBindingDiagnostics.check(Minecraft.getMinecraft(), ClientModEvents.OPEN_SETTINGS_KEY);
        if (ClientModEvents.OPEN_SETTINGS_KEY.isPressed()) {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.currentScreen == null) {
                mc.displayGuiScreen(FeedbackClient.getInstance().connection().connected() ? new MainScreen() : new ConnectionScreen(null));
            }
        }
    }
}
