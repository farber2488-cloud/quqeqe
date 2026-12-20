package com.quickmine.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.quickmine.QuickMine;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

@EventBusSubscriber(modid = QuickMine.MODID, value = Dist.CLIENT)
public final class ClientEvents {
    /**
     * Minecraft 26.3 moved from GLFW to SDL3, so key codes are now SDL scancodes.
     * The tilde / grave accent key (~, next to the "1" key) is SDL_SCANCODE_GRAVE = 53.
     */
    private static final int SCANCODE_GRAVE = 53;

    public static final KeyMapping.Category CATEGORY =
            new KeyMapping.Category(Identifier.fromNamespaceAndPath(QuickMine.MODID, "main"));

    /** Default key is the tilde key (~). It can be changed in Options > Controls. */
    public static final KeyMapping OPEN_MENU = new KeyMapping(
            "key.quickmine.open_menu", InputConstants.Type.KEYBOARD, SCANCODE_GRAVE, CATEGORY);

    private ClientEvents() {
    }

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.registerCategory(CATEGORY);
        event.register(OPEN_MENU);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        while (OPEN_MENU.consumeClick()) {
            // In 26.x the current screen lives in Minecraft#gui (was Minecraft#screen / setScreen).
            if (mc.player != null && mc.gui.screen() == null) {
                mc.gui.setScreen(new QuickMineScreen());
            }
        }
    }

    @SubscribeEvent
    public static void onLogin(ClientPlayerNetworkEvent.LoggingIn event) {
        ClientState.sync();
    }
}
