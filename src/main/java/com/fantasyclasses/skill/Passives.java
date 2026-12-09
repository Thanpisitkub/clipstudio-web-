package com.fantasyclasses.skill;

import com.fantasyclasses.config.FcConfig;
import com.fantasyclasses.core.ClassType;
import com.fantasyclasses.core.Leveling;
import com.fantasyclasses.core.StatMath;
import com.fantasyclasses.core.Tuning;
import com.fantasyclasses.data.PlayerClassData;
import com.fantasyclasses.party.PartyService;
import com.fantasyclasses.server.ClassManager;
import com.fantasyclasses.server.Kits;
import com.fantasyclasses.server.Msg;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.PlayLevelSoundEvent;
import net.minecraftforge.event.VanillaGameEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.CriticalHitEvent;
import net.minecraftforge.event.entity.player.PlayerXpEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The always-on class passives and the combat events of the mod. All handlers are static and registered on the Forge bus
 * (see {@code FantasyClasses}). Every handler is defensive: it only touches players that have a class and does nothing
 * on the client side.
 */
public final class Passives {
    private Passives() {}

    // ------------------------------------------------------------------ helpers

    /** the saved class data of a player without creating an entry (hot paths use this) */
    static PlayerClassData data(ServerPlayer p) {
        MinecraftServer s = p.getServer();
        if (s == null) return null;
        PlayerClassData d = ClassManager.find(s, p.getUUID());
        return d != null && d.hasClass() ? d : null;
    }

    static ClassType type(Entity e) {
        if (!(e instanceof ServerPlayer p)) return null;
        PlayerClassData d = data(p);
        return d == null ? null : d.classType();
    }

    /** melee, projectile and mob attacks: the damage a dodge or a parry can stop */
    static boolean isAttack(DamageSource src) {
        if (src.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || src.is(DamageTypeTags.IS_EXPLOSION)) return false;
        return src.is(DamageTypes.MOB_ATTACK) || src.is(DamageTypes.MOB_ATTACK_NO_AGGRO) || src.is(DamageTypes.PLAYER_ATTACK)
                || src.is(DamageTypes.STING) || src.is(DamageTypeTags.IS_PROJECTILE);
    }

    static boolean isMagic(DamageSource src) {
        return src.is(DamageTypes.MAGIC) || src.is(DamageTypes.INDIRECT_MAGIC) || src.is(DamageTypes.WITHER)
                || src.is(DamageTypes.DRAGON_BREATH);
    }

    static boolean isBoss(Entity e) {
        return e.getType().is(Tags.EntityTypes.BOSSES);
    }

    // ------------------------------------------------------------------ dodge / parry / invulnerability

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(LivingAttackEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.level().isClientSide) return;
        DamageSource src = e.getSource();
        if (src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        PlayerClassData d = data(p);
        if (d == null) return;
        PState st = PState.peek(p.getUUID());
        long now = p.getServer().getTickCount();

        // Falling Cherry Blossoms: nothing can touch the Samurai while the technique lasts
        if (st != null && st.invulnUntil >= now) {
            e.setCanceled(true);
            return;
        }
        // a hit during the damage cooldown would not land anyway: do not waste a parry or announce a dodge
        if (p.invulnerableTime > 10) return;

        Entity direct = src.getDirectEntity();
        Entity owner = src.getEntity();
        if (direct == null && owner == null) return;
        if (direct == p || owner == p) return;
        if (!isAttack(src)) return;
        Entity from = direct != null ? direct : owner;

        // Deflect & Counter
        if (d.classType() == ClassType.SAMURAI && st != null && st.parryUntil >= now && !Targeting.isBehind(p, from, -0.2)) {
            e.setCanceled(true);
            SamuraiSkills.parrySuccess(p, d, direct, owner);
            return;
        }

        double ch = dodgeChance(p, d, st);
        if (ch > 0.0 && p.getRandom().nextDouble() < ch) {
            e.setCanceled(true);
            if (p.level() instanceof ServerLevel l) {
                Fx.particles(l, ParticleTypes.POOF, p.position().add(0, 1.0, 0), 6, 0.3, 0.4, 0.3, 0.02);
                Fx.sound(l, p.position(), SoundEvents.PLAYER_ATTACK_NODAMAGE, 0.8F, 1.6F);
            }
            Msg.action(p, "msg.dodge");
        }
    }

    /** AGI based dodge chance, plus Meikyo Shisui for the Samurai */
    static double dodgeChance(ServerPlayer p, PlayerClassData d, PState st) {
        ClassType c = d.classType();
        double ch = StatMath.dodgeChance(c.stat(StatMath.AGI, d.level));
        if (c == ClassType.SAMURAI) {
            if (st != null && st.stillTicks >= Tuning.STILL_TICKS) ch += Tuning.MEIKYO_DODGE_STILL;
            if (p.getHealth() < p.getMaxHealth() * Tuning.MEIKYO_LOW_HP) ch += Tuning.MEIKYO_DODGE_LOW;
        }
        return StatMath.clamp(ch, 0.0, Tuning.DODGE_MAX);
    }

    // ------------------------------------------------------------------ damage modifiers

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        LivingEntity victim = e.getEntity();
        if (victim.level().isClientSide) return;
        DamageSource src = e.getSource();
        float amount = e.getAmount();
        float start = amount;

        Entity atk = src.getEntity();
        if (atk instanceof ServerPlayer a && a != victim) {
            PlayerClassData d = data(a);
            if (d != null) amount = attackerSide(a, d, victim, src, amount);
        }
        if (victim instanceof ServerPlayer v) {
            PlayerClassData d = data(v);
            if (d != null) amount = victimSide(v, d, src, amount);
        }
        if (amount != start) e.setAmount(Math.max(0.0F, amount));
    }

    private static float attackerSide(ServerPlayer a, PlayerClassData d, LivingEntity victim, DamageSource src, float amount) {
        ClassType c = d.classType();
        double m = 1.0;
        boolean melee = src.is(DamageTypes.PLAYER_ATTACK) && src.getDirectEntity() == a;
        // plain melee: the class stat counts (skills already got theirs in Dmg.scale)
        if (melee && !Dmg.inSkill()) {
            int stat = (c == ClassType.ROGUE || c == ClassType.SAMURAI) ? StatMath.DEX : StatMath.STR;
            m *= StatMath.meleeMult(c.stat(stat, d.level));
        }
        switch (c) {
            case NOVICE -> m *= 1.0 + Tuning.QUICK_LEARNER_DMG_PER_TIER * Leveling.tier(d.level);
            case WARRIOR -> m *= 1.0 + Tuning.FIGHTING_SPIRIT_MAX_DMG * StatMath.fightingSpirit(hpFraction(a));
            case SAMURAI -> m *= 1.0 + StatMath.bushidoBonus(victim.getMaxHealth(), a.getMaxHealth(), isBoss(victim));
            default -> { }
        }
        amount = (float) (amount * m);
        if (c == ClassType.SAMURAI && src.is(DamageTypes.PLAYER_ATTACK) && !src.is(DamageTypeTags.BYPASSES_ARMOR)
                && Kits.isKatana(a.getMainHandItem())) {
            amount = pierceArmor(victim, amount, Tuning.BLADE_ARMOR_PEN);
        }
        return amount;
    }

    private static float victimSide(ServerPlayer v, PlayerClassData d, DamageSource src, float amount) {
        if (src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return amount;
        ClassType c = d.classType();
        if (c == ClassType.WARRIOR) {
            amount = (float) (amount * (1.0 - Tuning.FIGHTING_SPIRIT_MAX_REDUCTION * StatMath.fightingSpirit(hpFraction(v))));
        } else if (c == ClassType.ACOLYTE && isMagic(src)) {
            amount = (float) (amount * (1.0 - StatMath.magicResist(c.stat(StatMath.WIS, d.level))));
        }
        return amount;
    }

    private static double hpFraction(LivingEntity e) {
        float max = e.getMaxHealth();
        return max <= 0.0F ? 1.0 : e.getHealth() / max;
    }

    /**
     * Makes the vanilla armor formula, which runs after this event, behave as if the victim had {@code pen} less
     * armor: finds the pre-armor damage that comes out as the damage against the reduced armor.
     */
    static float pierceArmor(LivingEntity victim, float amount, double pen) {
        float armor = victim.getArmorValue();
        if (armor <= 0.0F || amount <= 0.0F) return amount;
        float tough = (float) victim.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
        float k = (float) (1.0 - pen);
        float target = CombatRules.getDamageAfterAbsorb(amount, armor * k, tough * k);
        float x = amount;
        for (int i = 0; i < 4; i++) {
            float got = CombatRules.getDamageAfterAbsorb(x, armor, tough);
            if (got <= 1.0E-4F) break;
            x = Math.min(amount * 3.0F, x * (target / got));
        }
        return Math.max(amount, x);
    }

    // ------------------------------------------------------------------ critical hits of plain melee

    @SubscribeEvent
    public static void onCrit(CriticalHitEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.level().isClientSide) return;
        PlayerClassData d = data(p);
        if (d == null) return;
        ClassType c = d.classType();
        if (e.isVanillaCritical()) {
            if (c.critDamageBonus > 0.0) e.setDamageModifier((float) (e.getDamageModifier() + c.critDamageBonus));
            return;
        }
        if (p.getAttackStrengthScale(0.5F) < 0.9F) return;
        if (p.getRandom().nextDouble() < Dmg.critChance(p, d)) {
            e.setResult(Event.Result.ALLOW);
            e.setDamageModifier((float) Dmg.critMult(c));
        }
    }

    // ------------------------------------------------------------------ Quick Learner: more vanilla XP

    @SubscribeEvent
    public static void onXp(PlayerXpEvent.XpChange e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.level().isClientSide) return;
        if (type(p) != ClassType.NOVICE) return;
        int a = e.getAmount();
        if (a <= 0) return;
        double v = a * (1.0 + Tuning.QUICK_LEARNER_VANILLA_XP);
        int whole = (int) v;
        if (p.getRandom().nextDouble() < v - whole) whole++;
        e.setAmount(Math.max(a, whole));
    }

    // ------------------------------------------------------------------ Class EXP from kills

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        LivingEntity dead = e.getEntity();
        if (dead.level().isClientSide || dead instanceof Player || dead instanceof ArmorStand) return;
        if (!(e.getSource().getEntity() instanceof ServerPlayer killer)) return;
        if (data(killer) == null || Targeting.isFriend(killer, dead) || Targeting.isPet(dead)) return;
        long base = Leveling.killExp(dead.getMaxHealth(), Targeting.isHostile(dead), isBoss(dead));
        ClassManager.addExp(killer, base);
        int pct = FcConfig.SERVER.partyExpSharePercent.get();
        if (pct <= 0) return;
        double r2 = Tuning.KILL_EXP_PARTY_RANGE * Tuning.KILL_EXP_PARTY_RANGE;
        for (ServerPlayer m : PartyService.onlineMembers(killer)) {
            if (m == killer || m.level() != killer.level() || m.distanceToSqr(killer) > r2) continue;
            ClassManager.addExp(m, base * pct / 100.0);
        }
    }

    // ------------------------------------------------------------------ War Cry and Smoke Bomb: who monsters may target

    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent e) {
        if (!(e.getEntity() instanceof Mob mob) || mob.level().isClientSide) return;
        MinecraftServer s = mob.getServer();
        if (s == null) return;
        LivingEntity nt = e.getNewTarget();
        if (nt == null) return;
        if (Smoke.hides(mob, nt)) {
            e.setCanceled(true);
            return;
        }
        ServerPlayer taunter = WarriorSkills.tauntedBy(s, mob);
        if (taunter != null && nt != taunter && !Smoke.hides(mob, taunter)) e.setNewTarget(taunter);
    }

    // ------------------------------------------------------------------ Rogue: Silent Step

    @SubscribeEvent
    public static void onVisibility(LivingEvent.LivingVisibilityEvent e) {
        Entity ent = e.getEntity();
        if (!(ent instanceof ServerPlayer p) || type(p) != ClassType.ROGUE) return;
        double v = p.isCrouching() ? Tuning.SILENT_SNEAK_VISIBILITY : Tuning.SILENT_VISIBILITY;
        if (p.level().getMaxLocalRawBrightness(p.blockPosition()) <= 7) v *= Tuning.SILENT_DARK_VISIBILITY;
        e.modifyVisibility(v);
    }

    /** no step and swim vibrations from a Rogue (sculk sensors and wardens do not hear them) */
    @SubscribeEvent
    public static void onGameEvent(VanillaGameEvent e) {
        Entity cause = e.getCause();
        if (!(cause instanceof ServerPlayer p)) return;
        GameEvent ge = e.getVanillaEvent();
        if (ge != GameEvent.STEP && ge != GameEvent.SWIM) return;
        if (type(p) == ClassType.ROGUE) e.setCanceled(true);
    }

    /** quiet footsteps of a Rogue: step sounds that come from the Rogue's feet get a lower volume */
    @SubscribeEvent
    public static void onSound(PlayLevelSoundEvent.AtPosition e) {
        if (!(e.getLevel() instanceof ServerLevel l)) return;
        Holder<SoundEvent> h = e.getSound();
        if (h == null) return;
        ResourceLocation id;
        try {
            id = h.value().getLocation();
        } catch (RuntimeException ex) {
            return;
        }
        if (!id.getPath().endsWith(".step")) return;
        Vec3 pos = e.getPosition();
        for (ServerPlayer p : l.players()) {
            if (Math.abs(p.getX() - pos.x) > Tuning.STEP_SOUND_MATCH || Math.abs(p.getZ() - pos.z) > Tuning.STEP_SOUND_MATCH
                    || Math.abs(p.getY() - pos.y) > 1.5) continue;
            if (type(p) == ClassType.ROGUE) {
                e.setNewVolume(e.getNewVolume() * Tuning.SILENT_STEP_VOLUME);
                return;
            }
        }
    }

    // ------------------------------------------------------------------ Divine Grace and Bushido Spirit: effect resistance

    @SubscribeEvent
    public static void onEffect(MobEffectEvent.Applicable e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.level().isClientSide) return;
        MobEffect eff = e.getEffectInstance().getEffect();
        PlayerClassData d = data(p);
        if (d == null) return;
        ClassType c = d.classType();
        if (c == ClassType.SAMURAI && isFearOrConfusion(eff)) {
            e.setResult(Event.Result.DENY);
        } else if (c == ClassType.ACOLYTE && isCurse(eff)) {
            double ch = Tuning.GRACE_RESIST_BASE + Tuning.GRACE_RESIST_PER_TIER * (Leveling.tier(d.level) - 1);
            if (p.getRandom().nextDouble() < ch) {
                e.setResult(Event.Result.DENY);
                if (p.level() instanceof ServerLevel l) {
                    Fx.particles(l, ParticleTypes.END_ROD, p.position().add(0, 1.0, 0), 8, 0.35, 0.5, 0.35, 0.03);
                }
                Msg.action(p, "msg.grace.resist");
            }
        }
    }

    static boolean isCurse(MobEffect eff) {
        return eff == MobEffects.POISON || eff == MobEffects.WITHER || eff == MobEffects.DARKNESS || eff == MobEffects.UNLUCK
                || eff == MobEffects.DIG_SLOWDOWN;
    }

    /** vanilla "Nausea" and "Darkness" plus any modded effect whose name says fear or confusion */
    static boolean isFearOrConfusion(MobEffect eff) {
        if (eff == MobEffects.CONFUSION || eff == MobEffects.DARKNESS) return true;
        ResourceLocation id = ForgeRegistries.MOB_EFFECTS.getKey(eff);
        if (id == null || "minecraft".equals(id.getNamespace())) return false;
        String p = id.getPath();
        return p.contains("fear") || p.contains("confus") || p.contains("terror") || p.contains("fright") || p.contains("panic");
    }
}
