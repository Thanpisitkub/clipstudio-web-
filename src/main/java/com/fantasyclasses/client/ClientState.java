package com.fantasyclasses.client;

import com.fantasyclasses.core.ClassType;
import com.fantasyclasses.core.Lang;
import com.fantasyclasses.core.Leveling;
import com.fantasyclasses.core.SkillType;
import com.fantasyclasses.net.Packets;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Everything the client knows about the server side state: class, cooldowns, party, online list.
 * Only touched from the client main thread.
 */
public final class ClientState {
    public static final int CHAT_LOG_MAX = 60;

    public static String classId = "";
    public static int level = 1;
    public static long exp;
    public static long expNeed;
    public static float[] stats = new float[6];
    public static boolean unlockAll;
    public static boolean synced;

    /** game tick (advances only while the game is not paused) */
    public static long tick;
    public static final long[] cdEnd = new long[6];
    public static final int[] cdTotal = new int[6];
    /** tick at which a slot became ready again (for the little flash) */
    public static final long[] readyAt = new long[6];

    public static Packets.PartyState party;
    public static long partyAtMs;
    public static List<Packets.OnlineEntry> online = Collections.emptyList();
    public static long onlineAtMs;
    public static final List<String> partyLog = new ArrayList<>();
    /** invites that were pushed by the server and not answered yet (newest last) */
    public static final List<Packets.InviteInfo> pendingInvites = new ArrayList<>();
    public static final List<Long> pendingInviteAt = new ArrayList<>();

    private ClientState() {}

    public static void reset() {
        classId = "";
        level = 1;
        exp = 0;
        expNeed = 0;
        stats = new float[6];
        unlockAll = false;
        synced = false;
        java.util.Arrays.fill(cdEnd, 0L);
        java.util.Arrays.fill(cdTotal, 0);
        java.util.Arrays.fill(readyAt, 0L);
        party = null;
        partyAtMs = 0L;
        online = Collections.emptyList();
        onlineAtMs = 0L;
        partyLog.clear();
        pendingInvites.clear();
        pendingInviteAt.clear();
    }

    public static String t(String key, Object... args) { return Lang.t(key, args); }

    public static ClassType type() { return ClassType.byId(classId); }

    public static boolean hasClass() { return type() != null; }

    public static boolean unlocked(SkillType s) {
        ClassType c = type();
        return c != null && s.cls == c && (unlockAll || s.unlock <= level);
    }

    /** remaining cooldown ticks of a key slot (0 = ready) */
    public static int cooldownLeft(int slot) {
        if (slot < 0 || slot >= cdEnd.length) return 0;
        long left = cdEnd[slot] - tick;
        return left <= 0 ? 0 : (int) left;
    }

    public static void setCooldown(int slot, int ticks, int total) {
        if (slot < 0 || slot >= cdEnd.length) return;
        if (ticks <= 0) {
            if (cdEnd[slot] > tick) readyAt[slot] = tick;
            cdEnd[slot] = 0;
            cdTotal[slot] = 0;
            return;
        }
        cdEnd[slot] = tick + ticks;
        cdTotal[slot] = Math.max(ticks, total);
    }

    /** how long a slot's cooldown is expected to last at the current level (display only) */
    public static int expectedCooldown(SkillType s) {
        return (int) Math.max(10, Math.round(s.cooldownSec * 20.0 * Leveling.cooldownMult(level)));
    }

    public static boolean inParty() { return party != null && party.inParty; }

    public static UUID myId() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null ? new UUID(0L, 0L) : mc.player.getUUID();
    }

    public static boolean isLeader() { return inParty() && party.leader.equals(myId()); }

    /** seconds left of an invite counted from the moment the packet arrived */
    public static int secondsLeft(int secondsAtReceive, long receivedMs) {
        long gone = (System.currentTimeMillis() - receivedMs) / 1000L;
        return (int) Math.max(0L, secondsAtReceive - gone);
    }

    public static void addPartyLog(String line) {
        partyLog.add(line);
        while (partyLog.size() > CHAT_LOG_MAX) partyLog.remove(0);
    }

    public static void removeInvite(java.util.UUID partyId) {
        for (int i = pendingInvites.size() - 1; i >= 0; i--) {
            if (pendingInvites.get(i).partyId.equals(partyId)) {
                pendingInvites.remove(i);
                pendingInviteAt.remove(i);
            }
        }
    }
}
