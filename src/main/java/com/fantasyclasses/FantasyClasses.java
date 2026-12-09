package com.fantasyclasses;

import com.fantasyclasses.config.FcConfig;
import com.fantasyclasses.net.Net;
import com.fantasyclasses.registry.ModEffects;
import com.fantasyclasses.registry.ModParticles;
import com.mojang.logging.LogUtils;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(FantasyClasses.MODID)
public class FantasyClasses {
    public static final String MODID = "fantasyclasses";
    public static final Logger LOGGER = LogUtils.getLogger();

    public FantasyClasses() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, FcConfig.SERVER_SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, FcConfig.CLIENT_SPEC);
        ModEffects.register(modBus);
        ModParticles.register(modBus);
        modBus.addListener(this::commonSetup);
        MinecraftForge.EVENT_BUS.register(CommonEvents.class);
        MinecraftForge.EVENT_BUS.register(com.fantasyclasses.skill.Passives.class);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.fantasyclasses.client.ClientBootstrap.init(modBus));
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(Net::register);
    }
}
