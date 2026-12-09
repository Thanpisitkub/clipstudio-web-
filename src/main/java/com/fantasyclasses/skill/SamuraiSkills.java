package com.fantasyclasses.skill;

import com.fantasyclasses.core.ClassType;
import com.fantasyclasses.core.SkillType;
import com.fantasyclasses.core.Tuning;
import com.fantasyclasses.data.PlayerClassData;
import com.fantasyclasses.registry.ModEffects;
import com.fantasyclasses.server.ClassManager;
import com.fantasyclasses.server.Msg;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

/** Samurai / Blademaster: Iaijutsu, Deflect &amp; Counter, Crescent Moon Slash, Falling Cherry Blossoms. */
public final class SamuraiSkills {
    private SamuraiSkills() {}

    // ------------------------------------------------------------------ Iaijutsu: Gale Draw

    public static boolean iaijutsu(Ctx c) {
        ServerPlayer p = c.p;
        MinecraftServer server = c.server;
        boolean still = c.state().stillTicks >= Tuning.STILL_TICKS;
        c.lock(Tuning.IAI_FOCUS_TICKS + 3);
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Tuning.IAI_FOCUS_TICKS + 1, 6, false, false, false));
        Fx.sound(p, SoundEvents.ARMOR_EQUIP_CHAIN, 1.0F, 1.5F);
        UUID id = p.getUUID();
        Sched.repeat(0, 2, Math.max(1, Tuning.IAI_FOCUS_TICKS / 2), i -> {
            ServerPlayer pp = Sched.player(server, id);
            if (pp == null || !pp.isAlive()) return false;
            Fx.particles(pp.serverLevel(), ParticleTypes.ENCHANTED_HIT, pp.position().add(0, 1.0, 0), 5, 0.7, 0.5, 0.7, 0.3);
            return true;
        });
        Sched.later(Tuning.IAI_FOCUS_TICKS, () -> {
            ServerPlayer pp = Sched.player(server, id);
            if (pp == null || !pp.isAlive() || pp.isSpectator()) return;
            dash(pp, still);
        });
        return true;
    }

    private static void dash(ServerPlayer p, boolean still) {
        ServerLevel l = p.serverLevel();
        PlayerClassData d = ClassManager.get(p);
        if (d.classType() != ClassType.SAMURAI) return;
        Vec3 dir = Targeting.flatLook(p);
        Vec3 start = p.position();
        AABB bb = p.getBoundingBox();

        double dist = 0.0;
        for (double s = 0.5; s <= Tuning.IAI_DISTANCE + 1.0E-6; s += 0.5) {
            AABB nb = bb.move(dir.x * s, 0, dir.z * s);
            if (!l.noCollision(p, nb)) break;
            // never run off a ledge: some ground must be within 3 blocks under the new spot
            if (l.noCollision(p, new AABB(nb.minX, nb.minY - 3.0, nb.minZ, nb.maxX, nb.minY, nb.maxZ))) break;
            dist = s;
        }
        Vec3 end = start.add(dir.scale(dist));
        double reach = Math.max(dist, 2.0);
        double dmg = (Tuning.IAI_DAMAGE + Dmg.weaponBonus(p)) * Dmg.scale(d, Dmg.Kind.PHYSICAL);

        AABB box = new AABB(start, start.add(dir.scale(reach))).inflate(Tuning.IAI_WIDTH + 1.0, 1.5, Tuning.IAI_WIDTH + 1.0);
        int hits = 0;
        for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, box, x -> Targeting.canHurt(p, x))) {
            Vec3 v = e.position().subtract(start);
            double along = v.dot(dir);
            if (along < -0.5 || along > reach + 0.5) continue;
            Vec3 perp = v.subtract(dir.scale(along));
            if (Math.hypot(perp.x, perp.z) > Tuning.IAI_WIDTH + e.getBbWidth() / 2.0) continue;
            if (Math.abs(e.getY() - start.y) > 2.5) continue;
            if (Dmg.hit(p, e, dmg, Dmg.Kind.PHYSICAL, still ? Dmg.Opts.crit(0.0) : null)) {
                hits++;
                if (e.isAlive() && p.getRandom().nextDouble() < Tuning.IAI_BLEED_CHANCE) {
                    e.addEffect(new MobEffectInstance(ModEffects.BLEED.get(), Tuning.BLEED_TICKS, 0));
                }
            }
        }

        if (dist > 0.0) {
            p.connection.teleport(end.x, end.y, end.z, p.getYRot(), p.getXRot());
            p.setDeltaMovement(Vec3.ZERO);
            p.fallDistance = 0.0F;
        }
        p.swing(InteractionHand.MAIN_HAND, true);
        Vec3 a = start.add(0, 0.9, 0);
        Vec3 b = end.add(0, 0.9, 0);
        Fx.line(l, ParticleTypes.CLOUD, a, b, 0.7);
        Fx.line(l, ParticleTypes.SWEEP_ATTACK, a, b, 2.0);
        Fx.slashWave(l, a.add(b.subtract(a).scale(0.5)).add(0, 0.1, 0), dir);
        Fx.slashWave(l, b, dir);
        Fx.sound(l, start, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.6F);
        Fx.sound(l, end, SoundEvents.TRIDENT_RIPTIDE_1, 0.5F, 1.6F);
        if (hits > 0) ClassManager.addExp(p, Math.min(5, hits) * 1.0);
    }

    // ------------------------------------------------------------------ Deflect & Counter

    public static boolean parry(Ctx c) {
        ServerPlayer p = c.p;
        c.state().parryUntil = c.tick + Tuning.PARRY_WINDOW_TICKS;
        c.lock(3);
        p.swing(InteractionHand.MAIN_HAND, true);
        Vec3 front = p.getEyePosition().add(p.getLookAngle().scale(0.9));
        Fx.particles(c.level, ParticleTypes.CRIT, front, 5, 0.25, 0.25, 0.25, 0.05);
        Fx.sound(p, SoundEvents.ARMOR_EQUIP_IRON, 0.8F, 1.5F);
        Msg.action(p, "msg.parry.ready");
        return true;
    }

    /** called from the damage event when an attack from the front hits the raised stance */
    public static void parrySuccess(ServerPlayer p, PlayerClassData d, Entity direct, Entity owner) {
        MinecraftServer server = p.getServer();
        if (server == null) return;
        PState st = PState.of(p.getUUID());
        st.parryUntil = -1; // the stance is used up
        ServerLevel l = p.serverLevel();

        Vec3 front = p.getEyePosition().add(p.getLookAngle().scale(0.9));
        Fx.particles(l, ParticleTypes.CRIT, front, 14, 0.35, 0.35, 0.35, 0.3);
        Fx.particles(l, ParticleTypes.FLASH, front, 1, 0, 0, 0, 0);
        Fx.sound(p, SoundEvents.SHIELD_BLOCK, 1.0F, 1.4F);
        Fx.sound(p, SoundEvents.PLAYER_ATTACK_CRIT, 0.8F, 1.2F);
        Msg.action(p, "msg.parry.success");

        int left = ClassManager.cooldownLeft(d, SkillType.PARRY, ClassManager.now(server));
        if (left > 0) ClassManager.setCooldown(p, d, SkillType.PARRY, left / 2);

        LivingEntity foe = owner instanceof LivingEntity le ? le : direct instanceof LivingEntity le2 ? le2 : null;
        if (foe == null || !foe.isAlive() || foe.distanceToSqr(p) > Tuning.PARRY_COUNTER_RANGE * Tuning.PARRY_COUNTER_RANGE) return;
        if (!Targeting.canHurt(p, foe)) return;

        foe.knockback(0.6, p.getX() - foe.getX(), p.getZ() - foe.getZ());
        foe.hurtMarked = true;
        foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Tuning.PARRY_STAGGER_TICKS, 4, false, true, true));

        double dmg = Dmg.weaponDamage(p) * Tuning.PARRY_COUNTER_MULT * Dmg.scale(d, Dmg.Kind.PHYSICAL);
        UUID pid = p.getUUID();
        UUID fid = foe.getUUID();
        ResourceKey<Level> dim = l.dimension();
        Sched.later(1, () -> {
            ServerPlayer pp = Sched.player(server, pid);
            ServerLevel lv = server.getLevel(dim);
            if (pp == null || lv == null || !pp.isAlive()) return;
            Entity e = lv.getEntity(fid);
            if (e instanceof LivingEntity le3 && le3.isAlive() && Dmg.hit(pp, le3, dmg, Dmg.Kind.PHYSICAL, null)) {
                pp.swing(InteractionHand.MAIN_HAND, true);
                Fx.burst(lv, ParticleTypes.CRIT, le3, 12, 0.4, 0.3);
                ClassManager.addExp(pp, 2.0);
            }
        });
    }

    // ------------------------------------------------------------------ Crescent Moon Slash

    public static boolean crescentMoon(Ctx c) {
        ServerPlayer p = c.p;
        double dmg = (Tuning.CRESCENT_DAMAGE + Dmg.weaponBonus(p) * 0.5) * c.physScale();
        p.swing(InteractionHand.MAIN_HAND, true);
        Proj.crescent(c, dmg);
        return true;
    }

    // ------------------------------------------------------------------ Ultimate: Falling Cherry Blossoms

    public static boolean fallingBlossoms(Ctx c) {
        ServerPlayer p = c.p;
        LivingEntity t = Targeting.look(p, Tuning.BLOSSOM_RANGE, e -> Targeting.canHurt(p, e));
        if (t == null) {
            List<LivingEntity> near = Targeting.cone(p, Tuning.BLOSSOM_RANGE, 0.5);
            if (!near.isEmpty()) t = near.get(0);
        }
        if (t == null) {
            Msg.action(p, "msg.skill.no_target");
            return false;
        }
        MinecraftServer server = c.server;
        c.lock(Tuning.BLOSSOM_TICKS + 4);
        c.state().invulnUntil = c.tick + Tuning.BLOSSOM_TICKS + 3;
        UUID pid = p.getUUID();
        UUID tid = t.getUUID();
        double base = (Tuning.BLOSSOM_DAMAGE + Dmg.weaponBonus(p) * 0.5) * c.physScale();
        double startAngle = p.getRandom().nextDouble() * Math.PI * 2.0;
        Msg.action(p, "msg.blossoms.start");
        Fx.sound(p, SoundEvents.ENDER_DRAGON_FLAP, 0.8F, 1.6F);

        int period = Math.max(1, Tuning.BLOSSOM_TICKS / Tuning.BLOSSOM_HITS);
        Sched.repeat(0, period, Tuning.BLOSSOM_HITS, i -> {
            ServerPlayer pp = Sched.player(server, pid);
            if (pp == null || !pp.isAlive()) {
                endBlossoms(pid);
                return false;
            }
            ServerLevel l = pp.serverLevel();
            Entity te = l.getEntity(tid);
            if (!(te instanceof LivingEntity tt) || !tt.isAlive()) {
                endBlossoms(pid);
                return false;
            }
            Vec3 center = tt.position();
            Vec3 spot = pickSpot(l, pp, center, startAngle + i * 2.4);
            if (spot != null) {
                float yaw = (float) (Mth.atan2(center.z - spot.z, center.x - spot.x) * (180.0 / Math.PI)) - 90.0F;
                pp.connection.teleport(spot.x, spot.y, spot.z, yaw, 0.0F);
            }
            pp.setDeltaMovement(Vec3.ZERO);
            pp.fallDistance = 0.0F;
            boolean last = i == Tuning.BLOSSOM_HITS - 1;
            double dmg = base * (last ? Tuning.BLOSSOM_FINISH_MULT : Tuning.BLOSSOM_NORMAL_MULT);
            pp.swing(InteractionHand.MAIN_HAND, true);
            boolean ok = Dmg.hit(pp, tt, dmg, Dmg.Kind.PHYSICAL, last ? Dmg.Opts.forced() : null);
            if (ok && tt.isAlive()) tt.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 3, false, false, false));

            Vec3 mid = tt.getBoundingBox().getCenter();
            double a = (startAngle + i * 1.3);
            Fx.slashWave(l, mid, new Vec3(Math.cos(a), Math.sin(a * 1.7) * 0.6, Math.sin(a)));
            Fx.particles(l, ParticleTypes.CHERRY_LEAVES, mid, last ? 40 : 14, 1.0, 0.8, 1.0, 0.05);
            Fx.particles(l, ParticleTypes.SWEEP_ATTACK, mid, 1, 0.4, 0.4, 0.4, 0);
            Fx.sound(l, mid, last ? SoundEvents.PLAYER_ATTACK_CRIT : SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.8F + 0.08F * i);
            if (last) {
                Fx.particles(l, ParticleTypes.FLASH, mid, 1, 0, 0, 0, 0);
                Fx.sound(l, mid, SoundEvents.GENERIC_EXPLODE, 0.35F, 1.6F);
                endBlossoms(pid);
                if (ok) ClassManager.addExp(pp, 6.0);
            }
            return !last;
        });
        return true;
    }

    private static void endBlossoms(UUID pid) {
        PState ps = PState.peek(pid);
        if (ps != null) {
            ps.invulnUntil = -1;
            ps.castLockUntil = -1;
        }
    }

    /** a free spot on a circle around the target (tries a few angles and a smaller radius) */
    private static Vec3 pickSpot(ServerLevel l, ServerPlayer p, Vec3 center, double angle) {
        double[] radii = {Tuning.BLOSSOM_CIRCLE, Tuning.BLOSSOM_CIRCLE * 0.6};
        double[] turns = {0.0, Math.PI / 2, -Math.PI / 2, Math.PI};
        for (double r : radii) {
            for (double t : turns) {
                double a = angle + t;
                Vec3 cand = new Vec3(center.x + Math.cos(a) * r, center.y, center.z + Math.sin(a) * r);
                AABB moved = p.getBoundingBox().move(cand.subtract(p.position()));
                if (l.noCollision(p, moved)) return cand;
            }
        }
        return null;
    }
}
