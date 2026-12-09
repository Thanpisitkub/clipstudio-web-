package com.fantasyclasses.core;

/**
 * All skill / passive numbers in one place. The texts in tools/lang/classes.py describe these values, so change both
 * together. Ticks: 20 per second.
 */
public final class Tuning {
    private Tuning() {}

    // ---- Novice
    public static final double QUICK_LEARNER_CLASS_EXP = 0.25;
    public static final double QUICK_LEARNER_VANILLA_XP = 0.15;
    public static final double QUICK_LEARNER_DMG_PER_TIER = 0.02;
    public static final double BASIC_SLASH_RANGE = 3.0;
    public static final double BASIC_SLASH_ARC_COS = 0.5;       // +-60 degrees
    public static final double FIRST_AID_HEAL = 4.0;
    public static final int FIRST_AID_REGEN_TICKS = 100;
    public static final double INSPECT_RANGE = 20.0;

    // ---- Mage
    public static final double MANA_SENSE_RADIUS = 14.0;
    public static final double FIREBOLT_RANGE = 28.0;
    public static final double FIREBOLT_SPEED = 1.8;             // blocks per tick
    public static final double FIREBOLT_DAMAGE = 5.0;
    public static final int FIREBOLT_FIRE_SECONDS = 3;
    public static final int MANA_SHIELD_TICKS = 300;
    public static final int LUMINESCENCE_TICKS = 2400;
    public static final double LUMINESCENCE_PARTY_RADIUS = 8.0;

    // ---- Rogue
    public static final double BACKSTAB_RANGE = 3.5;
    public static final double BACKSTAB_DAMAGE = 4.0;
    public static final double BACKSTAB_MULT_SNEAK = 3.0;
    public static final double BACKSTAB_MULT_NORMAL = 1.2;
    public static final double BACKSTAB_BLEED_CHANCE = 0.40;
    public static final double LOCKPICK_RANGE = 5.0;
    public static final double SMOKE_RADIUS = 4.0;
    public static final int SMOKE_TICKS = 140;
    public static final double SILENT_VISIBILITY = 0.70;
    public static final double SILENT_SNEAK_VISIBILITY = 0.55;
    public static final double SILENT_DARK_VISIBILITY = 0.75;
    public static final float SILENT_STEP_VOLUME = 0.25f;

    // ---- Warrior
    public static final double FIGHTING_SPIRIT_START = 0.60;
    public static final double FIGHTING_SPIRIT_MAX_DMG = 0.20;
    public static final double FIGHTING_SPIRIT_MAX_REDUCTION = 0.15;
    public static final double SHIELD_BASH_DISTANCE = 4.0;
    public static final double SHIELD_BASH_DAMAGE = 4.0;
    public static final int SHIELD_BASH_STUN_TICKS = 30;
    public static final double WAR_CRY_RADIUS = 12.0;
    public static final int WAR_CRY_TICKS = 120;
    public static final int WAR_CRY_RESISTANCE_TICKS = 160;
    public static final double CLEAVE_RANGE = 3.5;
    public static final double CLEAVE_DAMAGE = 8.0;
    public static final int CLEAVE_WINDUP_TICKS = 10;
    public static final int SHIELD_DISABLE_TICKS = 100;

    // ---- Acolyte
    public static final double MINOR_HEAL_RANGE = 20.0;
    public static final double MINOR_HEAL_AMOUNT = 6.0;
    public static final double PURIFY_RADIUS = 8.0;
    public static final double BLESSING_RADIUS = 10.0;
    public static final int BLESSING_TICKS = 900;

    // ---- Samurai
    public static final int STILL_TICKS = 20;
    public static final double MEIKYO_DODGE_STILL = 0.15;
    public static final double MEIKYO_CRIT_STILL = 0.25;
    public static final double MEIKYO_LOW_HP = 0.40;
    public static final double MEIKYO_DODGE_LOW = 0.10;
    public static final double MEIKYO_CRIT_LOW = 0.15;
    public static final double BLADE_ATTACK_SPEED = 0.12;
    public static final double BLADE_ARMOR_PEN = 0.25;
    public static final double BUSHIDO_DMG = 0.10;
    public static final double BUSHIDO_BOSS_DMG = 0.15;
    public static final double BUSHIDO_HP_RATIO = 1.5;
    public static final int IAI_FOCUS_TICKS = 8;
    public static final double IAI_DISTANCE = 8.0;
    public static final double IAI_DAMAGE = 8.0;
    public static final double IAI_WIDTH = 1.6;
    public static final double IAI_BLEED_CHANCE = 0.35;
    public static final int PARRY_WINDOW_TICKS = 14;
    public static final double PARRY_COUNTER_MULT = 2.0;
    public static final double CRESCENT_WIDTH = 3.5;
    public static final double CRESCENT_RANGE = 14.0;
    public static final double CRESCENT_SPEED = 1.1;
    public static final double CRESCENT_DAMAGE = 6.0;
    public static final double BLOSSOM_RANGE = 14.0;
    public static final int BLOSSOM_HITS = 8;
    public static final int BLOSSOM_TICKS = 24;
    public static final double BLOSSOM_DAMAGE = 10.0;

    // ---- extra numbers used by the skill code
    public static final double BLESSING_CRIT = 0.10;
    public static final double BACKSTAB_CONE_COS = 0.60;
    public static final double BACKSTAB_BEHIND_DOT = -0.30;
    public static final double SHIELD_BASH_SPEED = 1.5;
    public static final int SHIELD_BASH_MAX_HITS = 3;
    public static final double SHIELD_BASH_SHIELD_MULT = 1.5;
    public static final int CLEAVE_ARMOR_DAMAGE = 12;
    public static final double CLEAVE_CONE_COS = 0.34;
    public static final int PARRY_STAGGER_TICKS = 24;
    public static final double PARRY_COUNTER_RANGE = 5.0;
    public static final double BLOSSOM_NORMAL_MULT = 0.4;
    public static final double BLOSSOM_FINISH_MULT = 1.5;
    public static final double BLOSSOM_CIRCLE = 2.2;
    public static final double HEAL_EXP_PER_HP = 0.5;
    public static final double KILL_EXP_FACTOR = 4.0;
    public static final double KILL_EXP_PASSIVE = 0.25;
    public static final double KILL_EXP_BOSS = 4.0;
    public static final double KILL_EXP_PARTY_RANGE = 32.0;

    // ---- passives (extra)
    public static final double GRACE_RESIST_BASE = 0.30;
    public static final double GRACE_RESIST_PER_TIER = 0.05;
    public static final int SENSE_PERIOD_TICKS = 10;
    public static final int SENSE_WARN_COOLDOWN_TICKS = 100;
    public static final double DODGE_MAX = 0.50;
    /** a Rogue step sound is only quietened when it comes from within this many blocks of the player */
    public static final double STEP_SOUND_MATCH = 0.7;

    // ---- shared
    public static final int BLEED_TICKS = 100;
    public static final double CRIT_BASE_MULT = 1.5;
}
