package com.fantasyclasses.core;

import java.util.ArrayList;
import java.util.List;

/**
 * The six starting classes. Pure data (no Minecraft classes) so it can be unit-tested with plain javac.
 * Stat order everywhere: STR, AGI, VIT, INT, WIS, DEX.
 */
public enum ClassType {
    NOVICE("novice", "Novice Adventurer", 0xD9C27C,
            new double[]{5, 5, 5, 5, 5, 5}, new double[]{0.5, 0.5, 0.5, 0.5, 0.5, 0.5}, 0.0, 0.20, 0.0),
    MAGE("mage", "Apprentice Mage", 0x7C6CF0,
            new double[]{3, 4, 3, 10, 9, 5}, new double[]{0.2, 0.3, 0.3, 0.8, 0.7, 0.4}, -6.0, 0.15, 0.0),
    ROGUE("rogue", "Rogue / Street Thief", 0x5FB77A,
            new double[]{5, 10, 4, 3, 3, 9}, new double[]{0.4, 0.8, 0.3, 0.2, 0.2, 0.7}, -2.0, 0.20, 0.0),
    WARRIOR("warrior", "Vanguard Warrior", 0xD9604C,
            new double[]{10, 4, 9, 2, 3, 4}, new double[]{0.8, 0.3, 0.7, 0.1, 0.2, 0.3}, 4.0, 0.35, 0.0),
    ACOLYTE("acolyte", "Acolyte / Novice Cleric", 0xF2D56B,
            new double[]{3, 4, 5, 6, 10, 4}, new double[]{0.2, 0.3, 0.4, 0.5, 0.8, 0.3}, -2.0, 0.20, 0.0),
    SAMURAI("samurai", "Samurai / Blademaster", 0xE0577D,
            new double[]{6, 9, 5, 3, 4, 10}, new double[]{0.5, 0.7, 0.4, 0.2, 0.3, 0.8}, 0.0, 0.25, 0.25);

    public static final String[] STAT_IDS = {"str", "agi", "vit", "int", "wis", "dex"};

    public final String id;
    public final String enName;
    /** accent colour (RGB) used by the UI */
    public final int color;
    public final double[] baseStats;
    public final double[] growth;
    /** extra max HP (in HP points, 2 = one heart) at level 1 */
    public final double hpBase;
    /** extra max HP per level above 1 */
    public final double hpPerLevel;
    /** extra critical damage multiplier (0.25 = +25%) */
    public final double critDamageBonus;

    ClassType(String id, String enName, int color, double[] baseStats, double[] growth,
              double hpBase, double hpPerLevel, double critDamageBonus) {
        this.id = id;
        this.enName = enName;
        this.color = color;
        this.baseStats = baseStats;
        this.growth = growth;
        this.hpBase = hpBase;
        this.hpPerLevel = hpPerLevel;
        this.critDamageBonus = critDamageBonus;
    }

    public static ClassType byId(String id) {
        if (id == null) return null;
        for (ClassType c : values()) if (c.id.equals(id)) return c;
        return null;
    }

    public static ClassType byOrdinal(int ord) {
        ClassType[] v = values();
        return ord >= 0 && ord < v.length ? v[ord] : null;
    }

    /** value of one stat at the given class level */
    public double stat(int statIndex, int level) {
        int lv = Math.max(1, Math.min(Leveling.MAX_LEVEL, level));
        return baseStats[statIndex] + growth[statIndex] * (lv - 1);
    }

    /** active skills in slot order */
    public List<SkillType> actives() {
        List<SkillType> out = new ArrayList<>();
        for (SkillType s : SkillType.values()) if (s.cls == this && s.active) out.add(s);
        out.sort((a, b) -> Integer.compare(a.order, b.order));
        return out;
    }

    public List<SkillType> passives() {
        List<SkillType> out = new ArrayList<>();
        for (SkillType s : SkillType.values()) if (s.cls == this && !s.active) out.add(s);
        out.sort((a, b) -> Integer.compare(a.order, b.order));
        return out;
    }

    /** the skill in a given active slot (0-5) or null */
    public SkillType activeAt(int slot) {
        List<SkillType> a = actives();
        return slot >= 0 && slot < a.size() ? a.get(slot) : null;
    }
}
