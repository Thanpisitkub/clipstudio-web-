package com.fantasyclasses.core;

/** Mild stat -> gameplay conversions (pure). All results are small on purpose: the classes are not overpowered. */
public final class StatMath {
    public static final int STR = 0, AGI = 1, VIT = 2, INT = 3, WIS = 4, DEX = 5;

    private StatMath() {}

    private static double over5(double v) { return v - 5.0; }

    public static double meleeMult(double str) { return 1.0 + 0.012 * over5(str); }

    public static double spellMult(double intel) { return 1.0 + 0.015 * over5(intel); }

    public static double healMult(double wis) { return 1.0 + 0.015 * over5(wis); }

    /** chance 0..0.5 */
    public static double critChance(double dex) { return clamp(0.02 + 0.004 * over5(dex), 0.0, 0.5); }

    /** chance 0..0.30 */
    public static double dodgeChance(double agi) { return clamp(0.006 * over5(agi), 0.0, 0.30); }

    /** movement speed multiplier bonus (e.g. 0.05 = +5%) */
    public static double moveSpeedBonus(double agi) { return clamp(0.004 * over5(agi), 0.0, 0.15); }

    /** attack speed multiplier bonus */
    public static double attackSpeedBonus(double agi) { return clamp(0.004 * over5(agi), 0.0, 0.15); }

    /** damage reduction against magic damage, 0..0.25 */
    public static double magicResist(double wis) { return clamp(0.004 * over5(wis), 0.0, 0.25); }

    /** extra max HP (HP points) the class gets at the given level */
    public static double maxHealthDelta(ClassType c, int level, double vit) {
        int lv = Math.max(1, Math.min(Leveling.MAX_LEVEL, level));
        double d = c.hpBase + c.hpPerLevel * (lv - 1) + 0.25 * Math.max(0.0, over5(vit));
        return clamp(d, -8.0, 24.0);
    }

    public static double clamp(double v, double lo, double hi) { return v < lo ? lo : Math.min(v, hi); }
}
