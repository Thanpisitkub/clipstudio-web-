package com.fantasyclasses.skill;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Short-lived per-player state of the skills. Never saved; cleared on logout and when the server stops. */
public final class PState {
    private static final Map<UUID, PState> MAP = new HashMap<>();

    /** server tick until which the Samurai's parry stance is up */
    public long parryUntil = -1;
    /** server tick until which the player takes no damage (Falling Cherry Blossoms) */
    public long invulnUntil = -1;
    /** server tick until which another skill cannot be started (wind-ups) */
    public long castLockUntil = -1;
    /** how many consecutive ticks the player did not move */
    public int stillTicks;
    public double lastX, lastY, lastZ;
    public boolean hasLast;
    /** server tick until which the Luminescence orb is active */
    public long luminUntil = -1;
    public boolean luminRunning;
    /** magical creatures noticed by Mana Sense in the last scan */
    public final Set<UUID> sensed = new HashSet<>();
    public long senseWarnAt;

    private PState() {}

    public static PState of(UUID id) { return MAP.computeIfAbsent(id, k -> new PState()); }

    public static PState peek(UUID id) { return MAP.get(id); }

    public static void forget(UUID id) { MAP.remove(id); }

    public static void clear() { MAP.clear(); }
}
