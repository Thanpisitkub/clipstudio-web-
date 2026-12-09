package com.fantasyclasses.skill;

import com.fantasyclasses.core.Tuning;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The Rogue's smoke clouds. Inside a cloud the caster and allies are invisible and a little faster, enemies are
 * blinded and lose their target, and monsters cannot pick a player that stands in the smoke as a new target.
 */
public final class Smoke {
    private static final List<Cloud> CLOUDS = new ArrayList<>();

    private Smoke() {}

    public static void clear() { CLOUDS.clear(); }

    public static int count() { return CLOUDS.size(); }

    public static void create(ServerLevel l, ServerPlayer owner, Vec3 at) {
        Vec3 center = settle(l, at);
        Cloud c = new Cloud(l.dimension(), owner.getUUID(), center);
        CLOUDS.add(c);
        Sched.add(c);
        Fx.sound(l, center, SoundEvents.FIRECHARGE_USE, 0.8F, 0.6F);
        Fx.sound(l, center, SoundEvents.GENERIC_EXTINGUISH_FIRE, 0.8F, 0.8F);
        Fx.particles(l, ParticleTypes.LARGE_SMOKE, center, 40, Tuning.SMOKE_RADIUS * 0.4, 0.6, Tuning.SMOKE_RADIUS * 0.4, 0.05);
    }

    /** moves the point down to the floor (at most 4 blocks) and 1 block up, so the cloud covers a standing player */
    private static Vec3 settle(ServerLevel l, Vec3 at) {
        BlockPos.MutableBlockPos bp = new BlockPos.MutableBlockPos(Math.floor(at.x), Math.floor(at.y), Math.floor(at.z));
        for (int i = 0; i < 5; i++) {
            if (!l.getBlockState(bp.below()).getCollisionShape(l, bp.below()).isEmpty()) break;
            bp.move(0, -1, 0);
        }
        return new Vec3(at.x, bp.getY() + 1.0, at.z);
    }

    /** true when the smoke hides {@code target} from {@code mob} (either of them stands inside a cloud) */
    public static boolean hides(Mob mob, LivingEntity target) {
        if (CLOUDS.isEmpty()) return false;
        for (Cloud c : CLOUDS) {
            if (c.left <= 0 || !c.dim.equals(mob.level().dimension())) continue;
            if (c.covers(mob.position()) || (target != null && c.covers(target.position()))) return true;
        }
        return false;
    }

    private static void loseTarget(Mob m) {
        if (m.getTarget() != null) m.setTarget(null);
        try {
            m.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
        } catch (Throwable ignored) {
            // mobs without a brain memory for it
        }
    }

    private static final class Cloud implements Sched.Ticker {
        final ResourceKey<Level> dim;
        final UUID owner;
        final Vec3 center;
        int left = Tuning.SMOKE_TICKS;
        int age;

        Cloud(ResourceKey<Level> dim, UUID owner, Vec3 center) {
            this.dim = dim;
            this.owner = owner;
            this.center = center;
        }

        boolean covers(Vec3 p) {
            double dx = p.x - center.x, dz = p.z - center.z, dy = p.y - center.y;
            return dx * dx + dz * dz <= Tuning.SMOKE_RADIUS * Tuning.SMOKE_RADIUS && dy > -2.0 && dy < 4.0;
        }

        @Override
        public boolean tick(MinecraftServer s) {
            ServerLevel l = s.getLevel(dim);
            if (l == null || --left <= 0) {
                left = 0;
                CLOUDS.remove(this);
                return false;
            }
            double r = Tuning.SMOKE_RADIUS;
            if (age % 2 == 0) {
                l.sendParticles(ParticleTypes.LARGE_SMOKE, center.x, center.y + 0.6, center.z, 8, r * 0.45, 0.7, r * 0.45, 0.004);
                l.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, center.x, center.y, center.z, 2, r * 0.4, 0.2, r * 0.4, 0.01);
            }
            if (age % 5 == 0) affect(s, l);
            age++;
            return true;
        }

        private void affect(MinecraftServer s, ServerLevel l) {
            ServerPlayer o = Sched.player(s, owner);
            if (o == null) return;
            double r = Tuning.SMOKE_RADIUS;
            AABB box = new AABB(center.x - r, center.y - 2.0, center.z - r, center.x + r, center.y + 4.0, center.z + r);
            for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, box, x -> x.isAlive() && covers(x.position()))) {
                if (Targeting.isFriend(o, e)) {
                    if (e instanceof Player) {
                        e.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30, 0, false, false, true));
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30, 0, false, false, true));
                    }
                } else if (Targeting.canHurt(o, e) && (e instanceof Player || Targeting.isHostile(e))) {
                    e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, false, true));
                    if (e instanceof Mob m) loseTarget(m);
                }
            }
        }
    }
}
