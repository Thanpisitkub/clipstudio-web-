package com.fantasyclasses.server;

import com.fantasyclasses.FantasyClasses;
import com.fantasyclasses.config.FcConfig;
import com.fantasyclasses.core.ClassType;
import com.fantasyclasses.core.Leveling;
import com.fantasyclasses.core.SkillType;
import com.fantasyclasses.core.StatMath;
import com.fantasyclasses.core.Tuning;
import com.fantasyclasses.data.ClassSavedData;
import com.fantasyclasses.data.PlayerClassData;
import com.fantasyclasses.net.Net;
import com.fantasyclasses.net.Packets;
import com.fantasyclasses.skill.Fx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Server side facade over the saved class data of players. */
public final class ClassManager {
    /** game tick at which the class selection window is (re)opened for a player without class */
    private static final Map<UUID, Long> OPEN_DUE = new HashMap<>();
    private static final long MAX_PLAUSIBLE_COOLDOWN = 20L * 60 * 10;

    private ClassManager() {}

    // ------------------------------------------------------------------ access

    public static PlayerClassData get(ServerPlayer p) {
        MinecraftServer s = p.getServer();
        PlayerClassData d = ClassSavedData.get(s).getOrCreate(p.getUUID());
        String n = p.getGameProfile().getName();
        if (n != null && !n.equals(d.name)) {
            d.name = n;
            mark(s);
        }
        return d;
    }

    public static PlayerClassData find(MinecraftServer s, UUID id) { return ClassSavedData.get(s).find(id); }

    public static ClassType type(ServerPlayer p) { return get(p).classType(); }

    public static void mark(MinecraftServer s) { ClassSavedData.get(s).setDirty(); }

    public static long now(MinecraftServer s) { return s.overworld().getGameTime(); }

    public static boolean unlocked(PlayerClassData d, SkillType s) {
        if (d.classType() != s.cls) return false;
        return s.unlock <= d.level || FcConfig.SERVER.unlockAllSkills.get();
    }

    // ------------------------------------------------------------------ cooldowns

    public static int cooldownLeft(PlayerClassData d, SkillType s, long now) {
        Long ready = d.cooldowns.get(s.id);
        if (ready == null) return 0;
        long left = ready - now;
        if (left <= 0 || left > MAX_PLAUSIBLE_COOLDOWN) return 0;
        return (int) left;
    }

    public static int effectiveCooldownTicks(PlayerClassData d, SkillType s) {
        return (int) Math.max(10, Math.round(s.cooldownSec * 20.0 * Leveling.cooldownMult(d.level)));
    }

    public static void setCooldown(ServerPlayer p, PlayerClassData d, SkillType s, int ticks) {
        if (ticks <= 0) {
            d.cooldowns.remove(s.id);
        } else {
            d.cooldowns.put(s.id, now(p.getServer()) + ticks);
        }
        mark(p.getServer());
        Net.toPlayer(p, new Packets.Cooldown(s.order, Math.max(0, ticks)));
    }

    // ------------------------------------------------------------------ sync

    public static void sync(ServerPlayer p) {
        PlayerClassData d = get(p);
        ClassType c = d.classType();
        long now = now(p.getServer());
        int[] cd = new int[6];
        float[] stats = new float[6];
        if (c != null) {
            List<SkillType> acts = c.actives();
            for (int i = 0; i < acts.size() && i < 6; i++) cd[i] = cooldownLeft(d, acts.get(i), now);
            for (int i = 0; i < 6; i++) stats[i] = (float) c.stat(i, d.level);
        }
        Net.toPlayer(p, new Packets.SyncClass(c == null ? "" : c.id, d.level, d.exp, Leveling.expToNext(d.level), cd, stats,
                FcConfig.SERVER.unlockAllSkills.get()));
    }

    // ------------------------------------------------------------------ class choice

    /** returns false when the player already has a class (and admin is false) */
    public static boolean choose(ServerPlayer p, ClassType t, boolean admin) {
        PlayerClassData d = get(p);
        if (d.hasClass() && !admin) {
            Msg.chat(p, "msg.class.already");
            sync(p);
            return false;
        }
        d.clearClass();
        d.classId = t.id;
        d.level = 1;
        d.exp = 0;
        d.kitGiven = false;
        if (FcConfig.SERVER.giveStarterKit.get()) {
            try {
                Kits.give(p, t);
                d.kitGiven = true;
            } catch (Throwable e) {
                FantasyClasses.LOGGER.error("Could not give the starter kit to {}", p.getGameProfile().getName(), e);
            }
        }
        mark(p.getServer());
        OPEN_DUE.remove(p.getUUID());
        StatApplier.apply(p);
        p.setHealth(p.getMaxHealth());
        sync(p);
        Msg.both(p, "msg.class.chosen", "@class." + t.id + ".name");
        if (d.kitGiven) Msg.chat(p, "msg.kit.given");
        if (p.level() instanceof ServerLevel l) {
            Fx.burst(l, ParticleTypes.END_ROD, p, 30, 0.6, 0.05);
            Fx.sound(l, p.position(), SoundEvents.PLAYER_LEVELUP, 0.8f, 1.2f);
        }
        return true;
    }

    /** admin: forget the class so the player can choose again */
    public static void reset(ServerPlayer p) {
        PlayerClassData d = get(p);
        d.clearClass();
        mark(p.getServer());
        StatApplier.clear(p);
        sync(p);
        Net.toPlayer(p, new Packets.OpenScreen(Packets.OpenScreen.CLASS_SELECT));
        Msg.chat(p, "msg.class.reset");
    }

    // ------------------------------------------------------------------ experience

    /** adds Class EXP (applies the server multiplier and the Novice's Quick Learner) */
    public static void addExp(ServerPlayer p, double base) {
        PlayerClassData d = get(p);
        ClassType c = d.classType();
        if (c == null || base <= 0 || d.level >= Leveling.MAX_LEVEL) return;
        double mult = FcConfig.SERVER.classExpMultiplier.get();
        if (c == ClassType.NOVICE) mult *= 1.0 + Tuning.QUICK_LEARNER_CLASS_EXP;
        long amount = Math.max(1L, Math.round(base * mult));
        Leveling.Gain g = Leveling.addExp(d.level, d.exp, amount);
        int old = d.level;
        d.level = g.level;
        d.exp = g.exp;
        mark(p.getServer());
        if (g.levelsGained > 0) {
            onLevelUp(p, d, old);
        } else {
            sync(p);
        }
    }

    public static void setLevel(ServerPlayer p, int level) {
        PlayerClassData d = get(p);
        if (!d.hasClass()) return;
        int old = d.level;
        d.level = Math.max(1, Math.min(Leveling.MAX_LEVEL, level));
        d.exp = 0;
        mark(p.getServer());
        if (d.level > old) onLevelUp(p, d, old);
        else {
            StatApplier.apply(p);
            sync(p);
        }
    }

    private static void onLevelUp(ServerPlayer p, PlayerClassData d, int oldLevel) {
        StatApplier.apply(p);
        p.setHealth(p.getMaxHealth());
        ClassType c = d.classType();
        Msg.both(p, "msg.level.up", d.level);
        if (c != null) {
            for (SkillType s : c.actives()) {
                if (s.unlock > oldLevel && s.unlock <= d.level) Msg.chat(p, "msg.skill.unlocked", "@" + s.nameKey());
            }
        }
        if (d.level >= Leveling.MAX_LEVEL) Msg.chat(p, "msg.level.max");
        if (p.level() instanceof ServerLevel l) {
            Fx.burst(l, ParticleTypes.TOTEM_OF_UNDYING, p, 24, 0.5, 0.3);
            Fx.sound(l, p.position(), SoundEvents.PLAYER_LEVELUP, 1.0f, 1.0f);
        }
        sync(p);
    }

    // ------------------------------------------------------------------ player lifecycle

    public static void onLogin(ServerPlayer p) {
        PlayerClassData d = get(p);
        StatApplier.apply(p);
        sync(p);
        if (!d.hasClass()) {
            OPEN_DUE.put(p.getUUID(), p.getServer().getTickCount() + 30L);
        } else {
            ClassType c = d.classType();
            Msg.chat(p, "msg.welcome.back", "@class." + c.id + ".name", d.level);
        }
    }

    public static void onLogout(ServerPlayer p) {
        OPEN_DUE.remove(p.getUUID());
    }

    /** after respawn / dimension change the transient attribute modifiers must be applied again */
    public static void onRespawn(ServerPlayer p) {
        StatApplier.apply(p);
        sync(p);
    }

    /** called every server tick: opens the class selection window for players that have none */
    public static void tick(MinecraftServer server) {
        long tick = server.getTickCount();
        if (tick % 20 != 0 && OPEN_DUE.isEmpty()) {
            return;
        }
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            PlayerClassData d = ClassSavedData.get(server).find(p.getUUID());
            boolean hasClass = d != null && d.hasClass();
            if (hasClass) {
                OPEN_DUE.remove(p.getUUID());
                continue;
            }
            Long due = OPEN_DUE.get(p.getUUID());
            if (due != null && tick >= due) {
                Net.toPlayer(p, new Packets.OpenScreen(Packets.OpenScreen.CLASS_SELECT));
                // keep nagging every 10 s while forced selection is on and the player still has no class
                if (FcConfig.SERVER.forceClassSelection.get()) OPEN_DUE.put(p.getUUID(), tick + 200L);
                else OPEN_DUE.remove(p.getUUID());
            }
        }
    }
}
