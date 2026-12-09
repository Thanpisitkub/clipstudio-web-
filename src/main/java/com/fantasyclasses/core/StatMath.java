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

    /** 0..1: how strongly Fighting Spirit is active (0 above 60% health, 1 at 10% health or less) */
    public static double fightingSpirit(double hpFraction) {
        double t = (Tuning.FIGHTING_SPIRIT_START - hpFraction) / (Tuning.FIGHTING_SPIRIT_START - 0.10);
        return clamp(t, 0.0, 1.0);
    }

    /** Bushido Spirit damage bonus against a stronger enemy (0, 0.10, or 0.15 for bosses) */
    public static double bushidoBonus(double targetMaxHealth, double ownMaxHealth, boolean boss) {
        if (boss) return Tuning.BUSHIDO_BOSS_DMG;
        if (ownMaxHealth > 0 && targetMaxHealth >= ownMaxHealth * Tuning.BUSHIDO_HP_RATIO) return Tuning.BUSHIDO_DMG;
        return 0.0;
    }

    /**
     * Rough danger rating of a monster for the Inspect skill: 0 harmless, 1 low, 2 medium, 3 high, 4 deadly.
     * Compares the monster's health * attack against the viewer's own health.
     */
    public static int threatLevel(double targetMaxHealth, double targetAttack, double ownMaxHealth) {
        double power = Math.max(1.0, targetMaxHealth) * (1.0 + Math.max(0.0, targetAttack) / 4.0);
        double ratio = power / (60.0 * Math.max(4.0, ownMaxHealth) / 20.0);
        if (targetAttack <= 0.0 && targetMaxHealth <= 12.0) return 0;
        if (ratio < 0.25) return 0;
        if (ratio < 0.70) return 1;
        if (ratio < 1.50) return 2;
        if (ratio < 3.50) return 3;
        return 4;
    }

    public static double clamp(double v, double lo, double hi) { return v < lo ? lo : Math.min(v, hi); }
}
