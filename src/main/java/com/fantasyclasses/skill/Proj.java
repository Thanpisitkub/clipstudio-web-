package com.fantasyclasses.skill;

import com.fantasyclasses.core.Tuning;
import com.fantasyclasses.server.ClassManager;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Server-ticked pseudo projectiles (no entities are spawned, so nothing can be left behind in the world):
 * the Firebolt, the Samurai's crescent wave and the Rogue's smoke bomb.
 */
public final class Proj {
    private Proj() {}

    private static Vec3 rightOf(Vec3 dir) {
        Vec3 r = dir.cross(new Vec3(0, 1, 0));
        return r.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : r.normalize();
    }

    // ================================================================== Firebolt

    public static void firebolt(Ctx c) {
        ServerPlayer p = c.p;
        Vec3 dir = p.getLookAngle();
        Vec3 start = p.getEyePosition().add(dir.scale(0.6)).add(rightOf(dir).scale(0.25)).add(0, -0.2, 0);
        double damage = Tuning.FIREBOLT_DAMAGE * c.magicScale();
        Sched.add(new Bolt(c.level.dimension(), p.getUUID(), start, dir, damage));
        Fx.sound(p, SoundEvents.BLAZE_SHOOT, 0.8F, 1.3F);
    }

    private static final class Bolt implements Sched.Ticker {
        final ResourceKey<Level> dim;
        final UUID owner;
        final Vec3 dir;
        final double damage;
        Vec3 pos;
        double left = Tuning.FIREBOLT_RANGE;
        int age;

        Bolt(ResourceKey<Level> dim, UUID owner, Vec3 pos, Vec3 dir, double damage) {
            this.dim = dim;
            this.owner = owner;
            this.pos = pos;
            this.dir = dir;
            this.damage = damage;
        }

        @Override
        public boolean tick(MinecraftServer s) {
            ServerLevel l = s.getLevel(dim);
            ServerPlayer p = Sched.player(s, owner);
            if (l == null || p == null || !p.isAlive()) return false;

            double step = Math.min(Tuning.FIREBOLT_SPEED, left);
            Vec3 end = pos.add(dir.scale(step));
            BlockHitResult bh = l.clip(new ClipContext(pos, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            boolean blocked = bh.getType() != HitResult.Type.MISS;
            Vec3 stop = blocked ? bh.getLocation() : end;

            LivingEntity hit = null;
            Vec3 hitAt = stop;
            double best = Double.MAX_VALUE;
            AABB sweep = new AABB(pos, stop).inflate(0.45);
            for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, sweep, x -> Targeting.canHurt(p, x))) {
                AABB bb = e.getBoundingBox().inflate(0.3);
                Vec3 at = null;
                if (bb.contains(pos)) {
                    at = pos;
                } else {
                    Optional<Vec3> r = bb.clip(pos, stop);
                    if (r.isPresent()) at = r.get();
                }
                if (at != null) {
                    double dd = at.distanceToSqr(pos);
                    if (dd < best) {
                        best = dd;
                        hit = e;
                        hitAt = at;
                    }
                }
            }
            if (hit != null) {
                impactEntity(l, p, hit, hitAt, damage);
                return false;
            }
            if (blocked) {
                impactBlock(l, stop);
                return false;
            }
            for (int i = 0; i < 3; i++) {
                Vec3 t = pos.add(dir.scale(step * i / 3.0));
                l.sendParticles(ParticleTypes.FLAME, t.x, t.y, t.z, 1, 0.04, 0.04, 0.04, 0.005);
                if (i == 0) l.sendParticles(ParticleTypes.SMALL_FLAME, t.x, t.y, t.z, 2, 0.08, 0.08, 0.08, 0.01);
            }
            pos = end;
            left -= step;
            age++;
            if (left <= 0.01 || age > 60) {
                Fx.particles(l, ParticleTypes.SMOKE, pos, 4, 0.1, 0.1, 0.1, 0.01);
                return false;
            }
            return true;
        }
    }

    private static void impactEntity(ServerLevel l, ServerPlayer p, LivingEntity t, Vec3 at, double damage) {
        boolean immune = t.fireImmune();
        boolean ok = Dmg.hit(p, t, immune ? damage * 0.5 : damage, Dmg.Kind.MAGIC, null);
        if (ok && !immune && t.isAlive()) t.setSecondsOnFire(Tuning.FIREBOLT_FIRE_SECONDS);
        Fx.particles(l, ParticleTypes.FLAME, at, 16, 0.25, 0.25, 0.25, 0.08);
        Fx.particles(l, ParticleTypes.LAVA, at, 4, 0.2, 0.2, 0.2, 0.0);
        Fx.particles(l, ParticleTypes.SMOKE, at, 6, 0.2, 0.2, 0.2, 0.02);
        Fx.sound(l, at, SoundEvents.FIRECHARGE_USE, 1.0F, 1.0F);
        if (ok) ClassManager.addExp(p, 1.0);
    }

    private static void impactBlock(ServerLevel l, Vec3 at) {
        Fx.particles(l, ParticleTypes.FLAME, at, 10, 0.2, 0.2, 0.2, 0.05);
        Fx.particles(l, ParticleTypes.SMOKE, at, 6, 0.2, 0.2, 0.2, 0.02);
        Fx.sound(l, at, SoundEvents.FIRE_EXTINGUISH, 0.6F, 1.4F);
    }

    // ================================================================== Crescent Moon Slash

    public static void crescent(Ctx c, double damage) {
        ServerPlayer p = c.p;
        Vec3 dir = p.getLookAngle();
        Vec3 start = p.position().add(0, p.getBbHeight() * 0.6, 0).add(dir.scale(0.8));
        Sched.add(new Wave(c.level.dimension(), p.getUUID(), start, dir, damage));
        Fx.sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.7F);
        Fx.sound(p, SoundEvents.TRIDENT_THROW, 0.6F, 1.5F);
    }

    private static final class Wave implements Sched.Ticker {
        final ResourceKey<Level> dim;
        final UUID owner;
        final Vec3 dir;
        final Vec3 side;
        final Vec3 up;
        final double damage;
        final Set<UUID> hit = new HashSet<>();
        Vec3 pos;
        double left = Tuning.CRESCENT_RANGE;
        int age;

        Wave(ResourceKey<Level> dim, UUID owner, Vec3 pos, Vec3 dir, double damage) {
            this.dim = dim;
            this.owner = owner;
            this.pos = pos;
            this.dir = dir;
            this.damage = damage;
            Vec3 sd = dir.cross(new Vec3(0, 1, 0));
            this.side = sd.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : sd.normalize();
            this.up = side.cross(dir).normalize();
        }

        @Override
        public boolean tick(MinecraftServer s) {
            ServerLevel l = s.getLevel(dim);
            ServerPlayer p = Sched.player(s, owner);
            if (l == null || p == null || !p.isAlive()) return false;

            double step = Math.min(Tuning.CRESCENT_SPEED, left);
            Vec3 end = pos.add(dir.scale(step));
            BlockHitResult bh = l.clip(new ClipContext(pos, end.add(dir.scale(0.3)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            boolean blocked = bh.getType() != HitResult.Type.MISS;
            Vec3 stop = blocked ? bh.getLocation() : end;
            double reach = Math.min(step, pos.distanceTo(stop));

            double half = Tuning.CRESCENT_WIDTH / 2.0;
            AABB box = new AABB(pos, stop).inflate(half + 0.5, 1.6, half + 0.5);
            for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, box, x -> Targeting.canHurt(p, x) && !hit.contains(x.getUUID()))) {
                Vec3 v = e.getBoundingBox().getCenter().subtract(pos);
                double along = v.dot(dir);
                if (along < -0.7 || along > reach + 0.7) continue;
                if (Math.abs(v.dot(side)) > half + e.getBbWidth() / 2.0) continue;
                if (Math.abs(v.dot(up)) > 1.3 + e.getBbHeight() / 2.0) continue;
                hit.add(e.getUUID());
                if (Dmg.hit(p, e, damage, Dmg.Kind.PHYSICAL, null)) ClassManager.addExp(p, 1.0);
            }

            Vec3 mid = pos.add(dir.scale(reach * 0.5));
            Fx.slashWave(l, mid, dir);
            for (int k = -2; k <= 2; k++) {
                Vec3 q = mid.add(side.scale(k * half / 2.2));
                l.sendParticles(ParticleTypes.CRIT, q.x, q.y, q.z, 1, 0.05, 0.05, 0.05, 0.02);
            }
            if (blocked) {
                Fx.particles(l, ParticleTypes.CRIT, stop, 8, 0.4, 0.4, 0.4, 0.1);
                Fx.sound(l, stop, SoundEvents.PLAYER_ATTACK_WEAK, 0.7F, 1.2F);
                return false;
            }
            pos = end;
            left -= step;
            age++;
            return left > 0.01 && age < 40;
        }
    }

    // ================================================================== Smoke bomb

    public static void smokeBomb(Ctx c) {
        ServerPlayer p = c.p;
        Vec3 look = p.getLookAngle();
        Vec3 start = p.getEyePosition().add(look.scale(0.5)).add(0, -0.25, 0);
        Vec3 vel = look.scale(0.95).add(0, 0.12, 0);
        Sched.add(new Bomb(c.level.dimension(), p.getUUID(), start, vel));
        Fx.sound(p, SoundEvents.SNOWBALL_THROW, 0.8F, 0.8F);
    }

    private static final class Bomb implements Sched.Ticker {
        final ResourceKey<Level> dim;
        final UUID owner;
        Vec3 pos;
        Vec3 vel;
        int age;

        Bomb(ResourceKey<Level> dim, UUID owner, Vec3 pos, Vec3 vel) {
            this.dim = dim;
            this.owner = owner;
            this.pos = pos;
            this.vel = vel;
        }

        @Override
        public boolean tick(MinecraftServer s) {
            ServerLevel l = s.getLevel(dim);
            ServerPlayer p = Sched.player(s, owner);
            if (l == null || p == null) return false;
            vel = vel.add(0, -0.05, 0);
            Vec3 end = pos.add(vel);
            BlockHitResult bh = l.clip(new ClipContext(pos, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            age++;
            if (bh.getType() != HitResult.Type.MISS) {
                Vec3 n = new Vec3(bh.getDirection().getStepX(), bh.getDirection().getStepY(), bh.getDirection().getStepZ());
                burst(l, p, bh.getLocation().add(n.scale(0.2)));
                return false;
            }
            if (age > 50) {
                burst(l, p, end);
                return false;
            }
            l.sendParticles(ParticleTypes.SMOKE, pos.x, pos.y, pos.z, 1, 0.02, 0.02, 0.02, 0.0);
            pos = end;
            return true;
        }

        private void burst(ServerLevel l, ServerPlayer p, Vec3 at) {
            Smoke.create(l, p, at);
        }
    }
}
