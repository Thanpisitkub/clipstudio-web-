package com.fantasyclasses.skill;

import com.fantasyclasses.config.FcConfig;
import com.fantasyclasses.core.ClassType;
import com.fantasyclasses.core.Leveling;
import com.fantasyclasses.core.StatMath;
import com.fantasyclasses.core.Tuning;
import com.fantasyclasses.data.PlayerClassData;
import com.fantasyclasses.registry.ModEffects;
import com.fantasyclasses.server.ClassManager;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Damage dealt by skills. Skill specific scaling (class stat, class level, server multiplier, critical hits) is done
 * here; the always-on passives (Quick Learner, Fighting Spirit, Bushido, armor piercing...) are applied to ALL damage of
 * the player in {@code Passives.onHurt}, so a skill never gets a passive twice.
 */
public final class Dmg {
    public enum Kind { PHYSICAL, MAGIC }

    public static final class Opts {
        /** extra critical chance for this hit */
        public double critBonus;
        public boolean forceCrit;
        public boolean noCrit;

        public static Opts none() { return new Opts(); }

        public static Opts crit(double bonus) {
            Opts o = new Opts();
            o.critBonus = bonus;
            return o;
        }

        public static Opts forced() {
            Opts o = new Opts();
            o.forceCrit = true;
            return o;
        }
    }

    /** > 0 while a skill is dealing damage (so the melee-only parts of the passives stay out of the way) */
    private static int depth;

    private Dmg() {}

    public static boolean inSkill() { return depth > 0; }

    /** class stat * class level multiplier for the damage of a skill */
    public static double scale(PlayerClassData d, Kind kind) {
        ClassType c = d.classType();
        if (c == null) return 1.0;
        double stat;
        if (kind == Kind.MAGIC) {
            stat = StatMath.spellMult(c.stat(StatMath.INT, d.level));
        } else if (c == ClassType.ROGUE || c == ClassType.SAMURAI) {
            stat = StatMath.meleeMult(c.stat(StatMath.DEX, d.level));
        } else {
            stat = StatMath.meleeMult(c.stat(StatMath.STR, d.level));
        }
        return stat * Leveling.powerMult(d.level);
    }

    /** the player's current attack damage (bare hands = 1, a stone sword about 4) */
    public static double weaponDamage(ServerPlayer p) { return p.getAttributeValue(Attributes.ATTACK_DAMAGE); }

    /** what the weapon adds on top of bare hands, so skills stay useful with better weapons */
    public static double weaponBonus(ServerPlayer p) { return Math.max(0.0, weaponDamage(p) - 1.0); }

    public static double critChance(ServerPlayer p, PlayerClassData d) {
        ClassType c = d.classType();
        if (c == null) return 0.0;
        double ch = StatMath.critChance(c.stat(StatMath.DEX, d.level));
        if (c == ClassType.SAMURAI) {
            PState st = PState.peek(p.getUUID());
            if (st != null && st.stillTicks >= Tuning.STILL_TICKS) ch += Tuning.MEIKYO_CRIT_STILL;
            if (p.getHealth() < p.getMaxHealth() * Tuning.MEIKYO_LOW_HP) ch += Tuning.MEIKYO_CRIT_LOW;
        }
        if (p.hasEffect(ModEffects.BLESSING.get())) ch += Tuning.BLESSING_CRIT;
        return StatMath.clamp(ch, 0.0, 0.9);
    }

    public static double critMult(ClassType c) {
        return Tuning.CRIT_BASE_MULT + (c == null ? 0.0 : c.critDamageBonus);
    }

    /** returns true when the target took damage */
    public static boolean hit(ServerPlayer p, LivingEntity target, double amount, Kind kind, Opts opts) {
        if (target == null || !target.isAlive() || target.isRemoved()) return false;
        Opts o = opts == null ? Opts.none() : opts;
        PlayerClassData d = ClassManager.get(p);
        ClassType c = d.classType();
        boolean crit = false;
        if (!o.noCrit) {
            crit = o.forceCrit || p.getRandom().nextDouble() < Math.min(0.95, critChance(p, d) + o.critBonus);
        }
        double dmg = amount * FcConfig.SERVER.skillDamageMultiplier.get();
        if (crit) dmg *= critMult(c);
        DamageSource src = kind == Kind.MAGIC ? p.damageSources().indirectMagic(p, p) : p.damageSources().playerAttack(p);
        target.invulnerableTime = 0;
        boolean ok;
        depth++;
        try {
            ok = target.hurt(src, (float) Math.max(0.0, dmg));
        } finally {
            depth--;
        }
        if (ok && crit && target.level() instanceof ServerLevel l) {
            Fx.burst(l, ParticleTypes.CRIT, target, 10, 0.4, 0.35);
            Fx.burst(l, ParticleTypes.ENCHANTED_HIT, target, 6, 0.4, 0.2);
        }
        return ok;
    }
}
