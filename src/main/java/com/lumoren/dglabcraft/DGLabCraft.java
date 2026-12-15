package com.lumoren.dglabcraft;

import com.lumoren.dglabcraft.events.DamageHandler;
import com.lumoren.dglabcraft.gui.DGLabCraftHUD;
import com.lumoren.dglabcraft.gui.MainScreen;
import com.lumoren.dglabcraft.network.FeedbackClient;
import com.lumoren.dglabcraft.gui.ConnectionScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;

public class DGLabCraft implements ClientModInitializer {
    public static final String MODID = "dglabcraft";
    public static final DamageHandler DAMAGE_HANDLER = new DamageHandler();


    @Override
    public void onInitializeClient() {
        ClientModEvents.register();



        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            handleOpenSettings(client);
            DAMAGE_HANDLER.sample(client);
        });

        HudRenderCallback.EVENT.register((guiGraphics, tickDelta) -> DGLabCraftHUD.render(guiGraphics));
    }

    private void handleOpenSettings(Minecraft minecraft) {
        ClientModEvents.checkKeyConflicts(minecraft);
        while (ClientModEvents.OPEN_SETTINGS_KEY.get().consumeClick()) {
            if (minecraft.screen == null) {
                ClientModEvents.logOpenedOnce();
                minecraft.setScreen(FeedbackClient.getInstance().connection().connected() ? new MainScreen() : new ConnectionScreen(null));
            }
        }
    }
}
