package com.fantasyclasses.client;

import com.fantasyclasses.FantasyClasses;
import com.fantasyclasses.client.hud.PartyOverlay;
import com.fantasyclasses.client.hud.SkillBarOverlay;
import com.fantasyclasses.client.particle.FcParticles;
import com.fantasyclasses.client.screen.SettingsScreen;
import com.fantasyclasses.config.FcConfig;
import com.fantasyclasses.core.Lang;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.event.config.ModConfigEvent;

/** Client only set-up: key bindings, HUD overlays, particle providers, language, settings button in the mod list. */
public final class ClientBootstrap {
    private ClientBootstrap() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(ClientBootstrap::onKeys);
        modBus.addListener(ClientBootstrap::onOverlays);
        modBus.addListener(ClientBootstrap::onParticles);
        modBus.addListener(ClientBootstrap::onConfigLoading);
        modBus.addListener(ClientBootstrap::onConfigReloading);
        MinecraftForge.EVENT_BUS.register(ClientEvents.class);
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new SettingsScreen(parent)));
    }

    private static void onKeys(RegisterKeyMappingsEvent e) { Keys.register(e); }

    private static void onOverlays(RegisterGuiOverlaysEvent e) {
        e.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "skill_bar", new SkillBarOverlay());
        e.registerAboveAll("party_list", new PartyOverlay());
    }

    private static void onParticles(RegisterParticleProvidersEvent e) { FcParticles.register(e); }

    private static void onConfigLoading(ModConfigEvent.Loading e) { applyLanguage(e); }

    private static void onConfigReloading(ModConfigEvent.Reloading e) { applyLanguage(e); }

    private static void applyLanguage(ModConfigEvent e) {
        try {
            if (e.getConfig().getSpec() == FcConfig.CLIENT_SPEC) Lang.setCurrent(FcConfig.CLIENT.language.get());
        } catch (Throwable t) {
            FantasyClasses.LOGGER.warn("Could not read the language setting: {}", t.toString());
        }
    }
}
