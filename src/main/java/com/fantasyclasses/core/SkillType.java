package com.fantasyclasses.core;

/**
 * Every skill of the six starting classes (Phase 1). Pure data.
 * Passives are always on from level 1; actives unlock at {@link #unlock} and use only a cooldown (no mana).
 */
public enum SkillType {
    // ---- Novice Adventurer
    QUICK_LEARNER("quick_learner", ClassType.NOVICE, false, 0, 1, 0, "Quick Learner"),
    BASIC_SLASH("basic_slash", ClassType.NOVICE, true, 0, 1, 2.5, "Basic Slash"),
    FIRST_AID("first_aid", ClassType.NOVICE, true, 1, 1, 20, "First Aid"),
    INSPECT("inspect", ClassType.NOVICE, true, 2, 5, 3, "Inspect"),

    // ---- Apprentice Mage
    MANA_SENSE("mana_sense", ClassType.MAGE, false, 0, 1, 0, "Mana Sense"),
    FIREBOLT("firebolt", ClassType.MAGE, true, 0, 1, 3, "Firebolt"),
    MANA_SHIELD("mana_shield", ClassType.MAGE, true, 1, 1, 40, "Mana Shield"),
    LUMINESCENCE("luminescence", ClassType.MAGE, true, 2, 5, 15, "Luminescence"),

    // ---- Rogue / Street Thief
    SILENT_STEP("silent_step", ClassType.ROGUE, false, 0, 1, 0, "Silent Step"),
    BACKSTAB("backstab", ClassType.ROGUE, true, 0, 1, 7, "Backstab"),
    LOCKPICKING("lockpicking", ClassType.ROGUE, true, 1, 1, 2, "Lockpicking"),
    SMOKE_BOMB("smoke_bomb", ClassType.ROGUE, true, 2, 5, 30, "Smoke Bomb"),

    // ---- Vanguard Warrior
    FIGHTING_SPIRIT("fighting_spirit", ClassType.WARRIOR, false, 0, 1, 0, "Fighting Spirit"),
    SHIELD_BASH("shield_bash", ClassType.WARRIOR, true, 0, 1, 10, "Shield Bash"),
    WAR_CRY("war_cry", ClassType.WARRIOR, true, 1, 1, 30, "War Cry"),
    HEAVY_CLEAVE("heavy_cleave", ClassType.WARRIOR, true, 2, 5, 14, "Heavy Cleave"),

    // ---- Acolyte / Novice Cleric
    DIVINE_GRACE("divine_grace", ClassType.ACOLYTE, false, 0, 1, 0, "Divine Grace"),
    MINOR_HEAL("minor_heal", ClassType.ACOLYTE, true, 0, 1, 8, "Minor Heal"),
    PURIFY("purify", ClassType.ACOLYTE, true, 1, 1, 18, "Purify"),
    BLESSING("blessing", ClassType.ACOLYTE, true, 2, 5, 45, "Blessing"),

    // ---- Samurai / Blademaster
    MEIKYO_SHISUI("meikyo_shisui", ClassType.SAMURAI, false, 0, 1, 0, "Meikyo Shisui"),
    WAY_OF_THE_BLADE("way_of_the_blade", ClassType.SAMURAI, false, 1, 1, 0, "Way of the Blade"),
    BUSHIDO_SPIRIT("bushido_spirit", ClassType.SAMURAI, false, 2, 1, 0, "Bushido Spirit"),
    IAIJUTSU("iaijutsu", ClassType.SAMURAI, true, 0, 1, 12, "Iaijutsu: Gale Draw"),
    PARRY("parry", ClassType.SAMURAI, true, 1, 1, 8, "Deflect & Counter"),
    CRESCENT_MOON("crescent_moon", ClassType.SAMURAI, true, 2, 5, 10, "Crescent Moon Slash"),
    FALLING_BLOSSOMS("falling_blossoms", ClassType.SAMURAI, true, 3, 12, 90, "Ultimate: Falling Cherry Blossoms");

    public final String id;
    public final ClassType cls;
    public final boolean active;
    /** slot order within the class (actives: 0-based key slot, passives: display order) */
    public final int order;
    public final int unlock;
    public final double cooldownSec;
    public final String enName;

    SkillType(String id, ClassType cls, boolean active, int order, int unlock, double cooldownSec, String enName) {
        this.id = id;
        this.cls = cls;
        this.active = active;
        this.order = order;
        this.unlock = unlock;
        this.cooldownSec = cooldownSec;
        this.enName = enName;
    }

    public static SkillType byId(String id) {
        if (id == null) return null;
        for (SkillType s : values()) if (s.id.equals(id)) return s;
        return null;
    }

    public String nameKey() { return "skill." + id + ".name"; }
    public String descKey() { return "skill." + id + ".desc"; }
}
