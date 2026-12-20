package com.quickmine;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@Mod(QuickMine.MODID)
public class QuickMine {
    public static final String MODID = "quickmine";
    public static final Logger LOGGER = LogUtils.getLogger();

    public QuickMine(IEventBus modEventBus, ModContainer modContainer) {
        // In NeoForge 26.3 the COMMON config type was renamed to LOCAL.
        modContainer.registerConfig(ModConfig.Type.LOCAL, Config.SPEC);
        modEventBus.addListener(this::registerPayloads);
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(SettingsPayload.TYPE, SettingsPayload.STREAM_CODEC, ServerEvents::handleSettings);
    }
}
