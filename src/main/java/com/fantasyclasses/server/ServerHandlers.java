package com.fantasyclasses.server;

import com.fantasyclasses.FantasyClasses;
import com.fantasyclasses.config.FcConfig;
import com.fantasyclasses.core.ClassType;
import com.fantasyclasses.party.PartyService;
import com.fantasyclasses.skill.SkillExec;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Entry points for client -> server messages. Everything is validated here; the client is never trusted. */
public final class ServerHandlers {
    private static final Map<UUID, long[]> RATE = new HashMap<>();

    private ServerHandlers() {}

    public static void chooseClass(ServerPlayer p, String id) {
        try {
            ClassType t = ClassType.byId(id);
            if (t == null) return;
            ClassManager.choose(p, t, false);
        } catch (Throwable e) {
            FantasyClasses.LOGGER.error("chooseClass failed for {}", p.getGameProfile().getName(), e);
        }
    }

    public static void useSkill(ServerPlayer p, int slot) {
        try {
            if (slot < 0 || slot > 5) return;
            if (!allow(p)) return;
            SkillExec.use(p, slot);
        } catch (Throwable e) {
            FantasyClasses.LOGGER.error("useSkill failed for {}", p.getGameProfile().getName(), e);
        }
    }

    public static void requestSync(ServerPlayer p) {
        try {
            ClassManager.sync(p);
            PartyService.sendState(p);
        } catch (Throwable e) {
            FantasyClasses.LOGGER.error("requestSync failed for {}", p.getGameProfile().getName(), e);
        }
    }

    public static void partyAction(ServerPlayer p, int action, UUID target, String text) {
        try {
            PartyService.handle(p, action, target, text);
        } catch (Throwable e) {
            FantasyClasses.LOGGER.error("partyAction {} failed for {}", action, p.getGameProfile().getName(), e);
        }
    }

    /** at most N skill packets per second per player */
    private static boolean allow(ServerPlayer p) {
        long now = p.getServer().getTickCount();
        long[] w = RATE.computeIfAbsent(p.getUUID(), k -> new long[]{now, 0});
        if (now - w[0] >= 20) {
            w[0] = now;
            w[1] = 0;
        }
        w[1]++;
        return w[1] <= FcConfig.SERVER.maxSkillPacketsPerSecond.get();
    }

    public static void forget(UUID id) { RATE.remove(id); }
}
