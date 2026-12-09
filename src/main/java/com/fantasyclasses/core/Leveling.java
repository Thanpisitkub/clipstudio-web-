package com.fantasyclasses.core;

/** Class level / EXP maths (pure). Class EXP is separate from vanilla XP. */
public final class Leveling {
    public static final int MAX_LEVEL = 30;

    private Leveling() {}

    /** EXP needed to go from {@code level} to {@code level + 1}; 0 at max level. */
    public static long expToNext(int level) {
        if (level >= MAX_LEVEL) return 0;
        int l = Math.max(1, level);
        return Math.round(40 + 10 * Math.pow(l - 1, 1.5));
    }

    /** 1..5 : a new "tier" every 6 levels. Used to scale skill power and cooldown. */
    public static int tier(int level) {
        int lv = Math.max(1, Math.min(MAX_LEVEL, level));
        return 1 + (lv - 1) / 6;
    }

    /** +10% skill power per tier above 1 */
    public static double powerMult(int level) {
        return 1.0 + 0.10 * (tier(level) - 1);
    }

    /** -4% cooldown per tier above 1 */
    public static double cooldownMult(int level) {
        return 1.0 - 0.04 * (tier(level) - 1);
    }

    /** Result of adding EXP: the new level / exp and how many levels were gained. */
    public static final class Gain {
        public final int level;
        public final long exp;
        public final int levelsGained;

        Gain(int level, long exp, int levelsGained) {
            this.level = level;
            this.exp = exp;
            this.levelsGained = levelsGained;
        }
    }

    public static Gain addExp(int level, long exp, long amount) {
        int lv = Math.max(1, Math.min(MAX_LEVEL, level));
        long e = Math.max(0, exp);
        if (amount <= 0) return new Gain(lv, e, 0);
        if (lv >= MAX_LEVEL) return new Gain(MAX_LEVEL, 0, 0);
        e += amount;
        int gained = 0;
        while (lv < MAX_LEVEL) {
            long need = expToNext(lv);
            if (e < need) break;
            e -= need;
            lv++;
            gained++;
        }
        if (lv >= MAX_LEVEL) e = 0;
        return new Gain(lv, e, gained);
    }

    /** Class EXP for killing a creature: grows with the square root of its health, small for passive animals. */
    public static long killExp(double maxHealth, boolean hostile, boolean boss) {
        double base = Math.sqrt(Math.max(1.0, maxHealth)) * Tuning.KILL_EXP_FACTOR;
        if (!hostile) base *= Tuning.KILL_EXP_PASSIVE;
        if (boss) base *= Tuning.KILL_EXP_BOSS;
        return Math.max(1L, Math.round(base));
    }

    /** total EXP needed to reach the given level from level 1 */
    public static long totalExpFor(int level) {
        long t = 0;
        for (int l = 1; l < Math.min(level, MAX_LEVEL); l++) t += expToNext(l);
        return t;
    }
}
