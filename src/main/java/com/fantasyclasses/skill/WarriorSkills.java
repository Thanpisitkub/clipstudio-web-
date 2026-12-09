package com.fantasyclasses.skill;

import com.fantasyclasses.core.Tuning;
import com.fantasyclasses.server.ClassManager;
import com.fantasyclasses.server.Msg;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.ToolActions;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Vanguard Warrior: Shield Bash, War Cry, Heavy Cleave. */
public final class WarriorSkills {
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    /** mob id -> who it must attack, and until when (War Cry) */
    private static final Map<UUID, Taunt> TAUNTS = new HashMap<>();

    private record Taunt(UUID player, long until) {}

    private WarriorSkills() {}

    public static void clear() { TAUNTS.clear(); }

    /** the player a monster is forced to attack right now, or null (used by the change-target event) */
    public static ServerPlayer tauntedBy(MinecraftServer s, Mob m) {
        if (TAUNTS.isEmpty()) return null;
        Taunt t = TAUNTS.get(m.getUUID());
        if (t == null) return null;
        if (s.getTickCount() > t.until) {
            TAUNTS.remove(m.getUUID());
            return null;
        }
        ServerPlayer p = Sched.player(s, t.player);
        if (p == null || !p.isAlive() || p.isSpectator()) {
            TAUNTS.remove(m.getUUID());
            return null;
        }
        return p;
    }

    // ------------------------------------------------------------------ Shield Bash

    public static boolean shieldBash(Ctx c) {
        ServerPlayer p = c.p;
        ServerLevel l = c.level;
        MinecraftServer server = c.server;
        boolean shield = p.getMainHandItem().canPerformAction(ToolActions.SHIELD_BLOCK) || p.getOffhandItem().canPerformAction(ToolActions.SHIELD_BLOCK);
        Vec3 dir = Targeting.flatLook(p);

        // do not charge into a wall: shorten the dash when something is in the way
        Vec3 from = p.position().add(0, 0.9, 0);
        double dist = Tuning.SHIELD_BASH_DISTANCE;
        BlockHitResult bh = l.clip(new ClipContext(from, from.add(dir.scale(dist + 0.6)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (bh.getType() != HitResult.Type.MISS) dist = Math.max(0.0, bh.getLocation().distanceTo(from) - 0.7);
        double speed = Tuning.SHIELD_BASH_SPEED * Math.max(0.2, Math.min(1.0, dist / Tuning.SHIELD_BASH_DISTANCE));

        double dmg = Tuning.SHIELD_BASH_DAMAGE * c.physScale() * (shield ? Tuning.SHIELD_BASH_SHIELD_MULT : 1.0);
        int stun = shield ? (int) Math.round(Tuning.SHIELD_BASH_STUN_TICKS * 1.5) : Tuning.SHIELD_BASH_STUN_TICKS;

        p.setDeltaMovement(dir.x * speed, Math.max(p.getDeltaMovement().y, 0.05), dir.z * speed);
        p.hurtMarked = true;
        p.swing(shield && !p.getMainHandItem().canPerformAction(ToolActions.SHIELD_BLOCK) ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND, true);
        Fx.sound(p, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.0F, 0.8F);
        c.lock(8);

        UUID id = p.getUUID();
        Set<UUID> hit = new HashSet<>();
        int[] count = {0};
        Sched.repeat(0, 1, 8, i -> {
            ServerPlayer pp = Sched.player(server, id);
            if (pp == null || !pp.isAlive()) return false;
            ServerLevel pl = pp.serverLevel();
            Fx.particles(pl, ParticleTypes.CLOUD, pp.position().add(0, 0.2, 0), 2, 0.2, 0.05, 0.2, 0.01);
            AABB box = pp.getBoundingBox().inflate(0.6, 0.3, 0.6).move(dir.scale(0.4));
            for (LivingEntity e : pl.getEntitiesOfClass(LivingEntity.class, box, x -> Targeting.canHurt(pp, x))) {
                if (!hit.add(e.getUUID())) continue;
                if (Dmg.hit(pp, e, dmg, Dmg.Kind.PHYSICAL, null)) {
                    e.knockback(0.9, -dir.x, -dir.z);
                    e.hurtMarked = true;
                    if (e.isAlive()) stun(e, stun);
                    Fx.burst(pl, ParticleTypes.CRIT, e, 8, 0.3, 0.3);
                    Fx.sound(pl, e.position(), shield ? SoundEvents.SHIELD_BLOCK : SoundEvents.PLAYER_ATTACK_STRONG, 1.0F, 0.9F);
                    ClassManager.addExp(pp, 1.0);
                    if (++count[0] >= Tuning.SHIELD_BASH_MAX_HITS) break;
                }
            }
            return count[0] < Tuning.SHIELD_BASH_MAX_HITS;
        });
        return true;
    }

    /** "dizzy": cannot move and hits for almost nothing for a short time */
    public static void stun(LivingEntity e, int ticks) {
        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 6, false, true, true));
        e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 1, false, false, true));
        if (e instanceof Mob m) m.getNavigation().stop();
    }

    // ------------------------------------------------------------------ War Cry

    public static boolean warCry(Ctx c) {
        ServerPlayer p = c.p;
        ServerLevel l = c.level;
        MinecraftServer server = c.server;
        double r = Tuning.WAR_CRY_RADIUS;
        List<Mob> mobs = l.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(r),
                m -> m instanceof Enemy && m.isAlive() && !m.getType().is(Tags.EntityTypes.BOSSES) && m.distanceToSqr(p) <= r * r
                        && Targeting.canHurt(p, m));
        long until = c.tick + Tuning.WAR_CRY_TICKS;
        Set<UUID> ids = new HashSet<>();
        for (Mob m : mobs) {
            TAUNTS.put(m.getUUID(), new Taunt(p.getUUID(), until));
            ids.add(m.getUUID());
            m.setTarget(p);
        }
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, Tuning.WAR_CRY_RESISTANCE_TICKS, 0, false, true, true));
        p.swing(InteractionHand.MAIN_HAND, true);

        Fx.sound(p, SoundEvents.RAVAGER_ROAR, 1.0F, 1.1F);
        Fx.sound(p, SoundEvents.EVOKER_PREPARE_ATTACK, 0.6F, 0.6F);
        Vec3 c0 = p.position();
        for (int k = 1; k <= 4; k++) {
            double rad = r * k / 4.0;
            Sched.later(k * 2, () -> {
                ServerPlayer pp = Sched.player(server, p.getUUID());
                if (pp == null) return;
                Fx.ring(pp.serverLevel(), ParticleTypes.CLOUD, c0, rad, (int) (rad * 5), 0.2);
                Fx.ring(pp.serverLevel(), ParticleTypes.CRIT, c0, rad, (int) (rad * 3), 0.6);
            });
        }
        if (!ids.isEmpty()) {
            UUID pid = p.getUUID();
            ResourceKey<Level> dim = l.dimension();
            Sched.repeat(10, 10, Tuning.WAR_CRY_TICKS / 10, i -> {
                ServerPlayer pp = Sched.player(server, pid);
                ServerLevel lv = server.getLevel(dim);
                if (pp == null || !pp.isAlive() || lv == null) return false;
                for (UUID mid : ids) {
                    Entity e = lv.getEntity(mid);
                    if (e instanceof Mob m && m.isAlive() && m.getTarget() != pp) m.setTarget(pp);
                }
                return true;
            });
            c.exp(Math.min(4, ids.size()));
        }
        return true;
    }

    // ------------------------------------------------------------------ Heavy Cleave

    public static boolean heavyCleave(Ctx c) {
        ServerPlayer p = c.p;
        MinecraftServer server = c.server;
        int windup = Tuning.CLEAVE_WINDUP_TICKS;
        c.lock(windup + 2);
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, windup + 2, 1, false, false, false));
        Fx.sound(p, SoundEvents.ARMOR_EQUIP_IRON, 1.0F, 0.6F);
        double base = (Tuning.CLEAVE_DAMAGE + Dmg.weaponBonus(p)) * c.physScale();
        UUID id = p.getUUID();

        Sched.repeat(0, 2, Math.max(1, windup / 2), i -> {
            ServerPlayer pp = Sched.player(server, id);
            if (pp == null || !pp.isAlive()) return false;
            Fx.particles(pp.serverLevel(), ParticleTypes.CRIT, pp.position().add(0, 1.4, 0), 5, 0.5, 0.4, 0.5, 0.25);
            return true;
        });
        Sched.later(windup, () -> {
            ServerPlayer pp = Sched.player(server, id);
            if (pp == null || !pp.isAlive()) return;
            strike(pp, base);
        });
        return true;
    }

    private static void strike(ServerPlayer p, double dmg) {
        ServerLevel l = p.serverLevel();
        Vec3 dir = Targeting.flatLook(p);
        p.swing(InteractionHand.MAIN_HAND, true);
        Vec3 chest = p.position().add(0, 1.2, 0);
        for (int k = -1; k <= 1; k++) {
            double a = Math.toRadians(40.0 * k);
            Vec3 d = new Vec3(dir.x * Math.cos(a) - dir.z * Math.sin(a), 0, dir.x * Math.sin(a) + dir.z * Math.cos(a));
            Fx.particles(l, ParticleTypes.SWEEP_ATTACK, chest.add(d.scale(1.8)), 1, 0, 0, 0, 0);
        }
        Fx.particles(l, ParticleTypes.EXPLOSION, chest.add(dir.scale(2.2)), 1, 0, 0, 0, 0);
        Fx.sound(p, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.0F, 0.7F);
        Fx.sound(p, SoundEvents.ANVIL_LAND, 0.4F, 1.4F);

        int hits = 0;
        for (LivingEntity t : Targeting.cone(p, Tuning.CLEAVE_RANGE, Tuning.CLEAVE_CONE_COS)) {
            if (t instanceof Player tp) breakShield(tp);
            if (!Dmg.hit(p, t, dmg, Dmg.Kind.PHYSICAL, null)) continue;
            hits++;
            t.knockback(0.8, -dir.x, -dir.z);
            t.hurtMarked = true;
            for (EquipmentSlot es : ARMOR) {
                ItemStack a = t.getItemBySlot(es);
                if (!a.isEmpty() && a.isDamageableItem()) a.hurtAndBreak(Tuning.CLEAVE_ARMOR_DAMAGE, t, e -> e.broadcastBreakEvent(es));
            }
            Fx.burst(l, ParticleTypes.CRIT, t, 10, 0.4, 0.3);
        }
        if (hits > 0) ClassManager.addExp(p, Math.min(4, hits) * 1.0);
    }

    /** a raised shield is put on cooldown and lowered, so the blow cannot be blocked */
    private static void breakShield(Player t) {
        if (!t.isBlocking()) return;
        ItemStack use = t.getUseItem();
        t.getCooldowns().addCooldown(use.getItem(), Tuning.SHIELD_DISABLE_TICKS);
        t.stopUsingItem();
        t.level().broadcastEntityEvent(t, (byte) 30);
        if (t instanceof ServerPlayer sp) Msg.action(sp, "msg.shield.broken");
    }
}
