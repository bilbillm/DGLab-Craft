package com.lumoren.dglabcraft.gui;

import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.ForgeLayeredDraw;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class HudCompatibilityTest {
    private static final String HUD = DGLabCraftHUD.class.getName();

    @Test
    void earlyForgeCanInspectAndRegisterHudWithoutLayerApi() throws Exception {
        // Load the real compiled HUD with only the two missing Forge 52.0.0 types hidden.
        ClassLoader earlyForge = new ClassLoader(getClass().getClassLoader()) {
            @Override
            protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
                if (name.startsWith(HUD) || name.equals("net.minecraftforge.client.event.AddGuiOverlayLayersEvent")
                        || name.equals("net.minecraftforge.client.gui.overlay.ForgeLayeredDraw")) {
                    throw new ClassNotFoundException(name);
                }
                return super.loadClass(name, resolve);
            }
        };
        URL classes = DGLabCraftHUD.class.getProtectionDomain().getCodeSource().getLocation();
        try (URLClassLoader client = new URLClassLoader(new URL[]{classes}, earlyForge)) {
            Class<?> hud = client.loadClass(HUD);
            assertSame(client, hud.getClassLoader());
            hud.getDeclaredMethods(); // FML resolves all handler signatures during discovery.
            assertRegistration(hud, List.of(), List.of(CustomizeGuiOverlayEvent.Chat.class));
        }
    }

    @Test
    void currentForgeRegistersOnlyTheOriginalLayerListener() throws Exception {
        assertRegistration(DGLabCraftHUD.class, List.of(AddGuiOverlayLayersEvent.class), List.of());
    }

    @Test
    void hudIsAddedToTheStackThatOwnsTheVanillaHotbar() {
        ForgeLayeredDraw root = new ForgeLayeredDraw(ForgeLayeredDraw.VANILLA_ROOT);
        ForgeLayeredDraw preSleep = new ForgeLayeredDraw(ForgeLayeredDraw.PRE_SLEEP_STACK);
        LayeredDraw.Layer hotbar = (graphics, time) -> {};
        preSleep.add(ForgeLayeredDraw.HOTBAR, hotbar);
        root.add(ForgeLayeredDraw.PRE_SLEEP_STACK, preSleep, () -> true);

        DGLabCraftHUD.LayeredHud.onAddGuiOverlayLayers(new AddGuiOverlayLayersEvent(root));

        ResourceLocation hud = ResourceLocation.fromNamespaceAndPath("dglabcraft", "hud");
        assertSame(hotbar, preSleep.getLayer(ForgeLayeredDraw.HOTBAR));
        assertNotNull(preSleep.getLayer(hud));
        assertNull(root.getLayer(hud));
    }

    private static void assertRegistration(Class<?> hud, List<Class<?>> modEvents, List<Class<?>> gameEvents)
            throws Exception {
        List<Class<?>> mod = new ArrayList<>(), game = new ArrayList<>();
        hud.getMethod("register", IEventBus.class, IEventBus.class).invoke(null, capture(mod), capture(game));
        assertEquals(modEvents, mod);
        assertEquals(gameEvents, game);
    }

    private static IEventBus capture(List<Class<?>> events) {
        return (IEventBus) Proxy.newProxyInstance(IEventBus.class.getClassLoader(), new Class<?>[]{IEventBus.class},
                (proxy, method, args) -> {
                    assertEquals("register", method.getName());
                    for (var handler : ((Class<?>) args[0]).getDeclaredMethods()) {
                        if (handler.isAnnotationPresent(SubscribeEvent.class)) {
                            events.add(handler.getParameterTypes()[0]);
                        }
                    }
                    return null;
                });
    }
}
