package com.fantasyclasses;

import com.fantasyclasses.party.PartyCommands;
import com.fantasyclasses.party.PartyService;
import com.fantasyclasses.server.ClassManager;
import com.fantasyclasses.server.FcCommands;
import com.fantasyclasses.server.ServerHandlers;
import com.fantasyclasses.skill.Sched;
import com.fantasyclasses.skill.PState;
import com.fantasyclasses.skill.SkillExec;
import com.fantasyclasses.skill.SkillTick;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Server lifecycle, player lifecycle and the tick. Combat events are in {@code skill.Passives}. */
public final class CommonEvents {
    private static int tickErrors;

    private CommonEvents() {}

    // ------------------------------------------------------------------ server

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent e) {
        SkillExec.clearAll();
        PartyService.onServerStarting(e.getServer());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent e) {
        SkillExec.clearAll();
        PartyService.onServerStopped();
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        FcCommands.register(e.getDispatcher());
        PartyCommands.register(e.getDispatcher());
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        MinecraftServer server = e.getServer();
        if (server == null) return;
        try {
            Sched.tick(server);
            SkillTick.tick(server);
            ClassManager.tick(server);
            PartyService.tick(server);
        } catch (Throwable t) {
            if (tickErrors++ < 5) FantasyClasses.LOGGER.error("Fantasy Classes tick failed", t);
        }
    }

    // ------------------------------------------------------------------ players

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        try {
            ClassManager.onLogin(p);
            PartyService.onLogin(p);
        } catch (Throwable t) {
            FantasyClasses.LOGGER.error("Login handling failed for {}", p.getGameProfile().getName(), t);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        try {
            PartyService.onLogout(p);
            ClassManager.onLogout(p);
        } catch (Throwable t) {
            FantasyClasses.LOGGER.error("Logout handling failed for {}", p.getGameProfile().getName(), t);
        } finally {
            PState.forget(p.getUUID());
            ServerHandlers.forget(p.getUUID());
        }
    }

    /** attribute modifiers are transient: a new player object after death needs them again */
    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        try {
            ClassManager.onRespawn(p);
            PartyService.sendState(p);
        } catch (Throwable t) {
            FantasyClasses.LOGGER.error("Respawn handling failed for {}", p.getGameProfile().getName(), t);
        }
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        try {
            ClassManager.onRespawn(p);
        } catch (Throwable t) {
            FantasyClasses.LOGGER.error("Dimension change handling failed for {}", p.getGameProfile().getName(), t);
        }
    }

    // ------------------------------------------------------------------ party chat

    /** while party chat is on, normal chat goes to the party only */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onChat(ServerChatEvent e) {
        ServerPlayer p = e.getPlayer();
        if (p == null) return;
        try {
            if (PartyService.onChat(p, e.getRawText())) e.setCanceled(true);
        } catch (Throwable t) {
            FantasyClasses.LOGGER.error("Party chat failed for {}", p.getGameProfile().getName(), t);
        }
    }
}
