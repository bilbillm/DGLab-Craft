package com.lumoren.dglabcraft;

import com.lumoren.dglabcraft.events.DamageHandler;
import com.lumoren.dglabcraft.gui.DGLabCraftHUD;
import com.lumoren.dglabcraft.gui.MainScreen;
import com.lumoren.dglabcraft.network.FeedbackClient;
import com.lumoren.dglabcraft.gui.ConnectionScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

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

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MODID, "hud"),
            (guiGraphics, deltaTracker) -> DGLabCraftHUD.render(guiGraphics));
    }

    private void handleOpenSettings(Minecraft minecraft) {
        KeyBindingDiagnostics.check(minecraft, ClientModEvents.OPEN_SETTINGS_KEY.get());
        while (ClientModEvents.OPEN_SETTINGS_KEY.get().consumeClick()) {
            if (minecraft.gui.screen() == null) {
                minecraft.gui.setScreen(FeedbackClient.getInstance().connection().connected() ? new MainScreen() : new ConnectionScreen(null));
            }
        }
    }
}
