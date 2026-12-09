package com.fantasyclasses.skill;

import com.fantasyclasses.FantasyClasses;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.IntPredicate;

/**
 * Tiny server-tick scheduler for timed skills (wind-ups, projectiles, clouds...). Tasks never keep player or level
 * objects alive: they look them up again by UUID on every tick. Everything is dropped when the server stops.
 */
public final class Sched {
    /** return false to finish */
    public interface Ticker {
        boolean tick(MinecraftServer server);
    }

    private static final List<Ticker> ACTIVE = new ArrayList<>();
    private static final List<Ticker> PENDING = new ArrayList<>();

    private Sched() {}

    public static void add(Ticker t) { PENDING.add(t); }

    /** run once after {@code ticks} server ticks */
    public static void later(int ticks, Runnable r) {
        int[] left = {Math.max(1, ticks)};
        add(s -> {
            if (--left[0] > 0) return true;
            r.run();
            return false;
        });
    }

    /**
     * Runs body(i) for i = 0..times-1. The first run happens after {@code delay} ticks, then every {@code period}
     * ticks. The body returns false to stop early.
     */
    public static void repeat(int delay, int period, int times, IntPredicate body) {
        int[] st = {Math.max(0, delay), 0};
        add(s -> {
            if (st[0] > 0) {
                st[0]--;
                return true;
            }
            boolean go = body.test(st[1]);
            st[1]++;
            st[0] = Math.max(0, period - 1);
            return go && st[1] < times;
        });
    }

    public static void tick(MinecraftServer server) {
        if (!PENDING.isEmpty()) {
            ACTIVE.addAll(PENDING);
            PENDING.clear();
        }
        for (int i = 0; i < ACTIVE.size(); i++) {
            Ticker t = ACTIVE.get(i);
            boolean keep;
            try {
                keep = t.tick(server);
            } catch (Throwable e) {
                FantasyClasses.LOGGER.error("A timed skill task failed and was dropped", e);
                keep = false;
            }
            if (!keep) {
                ACTIVE.remove(i);
                i--;
            }
        }
    }

    public static void clear() {
        ACTIVE.clear();
        PENDING.clear();
    }

    public static int size() { return ACTIVE.size() + PENDING.size(); }

    /** the online player with this id or null */
    public static ServerPlayer player(MinecraftServer s, UUID id) {
        if (s == null || id == null) return null;
        ServerPlayer p = s.getPlayerList().getPlayer(id);
        return p != null && !p.isRemoved() ? p : null;
    }
}
