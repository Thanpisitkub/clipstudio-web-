package com.fantasyclasses.skill;

import com.fantasyclasses.config.FcConfig;
import com.fantasyclasses.party.PartyService;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/** Who may a skill hit / help, and how targets are found. All the rules are in one place. */
public final class Targeting {
    private Targeting() {}

    // ------------------------------------------------------------------ relations

    public static boolean isPartyMember(ServerPlayer p, Entity e) {
        return e instanceof Player && PartyService.sameParty(p.getUUID(), e.getUUID());
    }

    /** a tame animal that belongs to a player */
    public static boolean isPet(Entity e) {
        return e instanceof OwnableEntity o && o.getOwnerUUID() != null;
    }

    /** the caster, party members and the pets of the caster or party members */
    public static boolean isFriend(ServerPlayer p, Entity e) {
        if (e == p) return true;
        if (isPartyMember(p, e)) return true;
        if (e instanceof OwnableEntity o && o.getOwnerUUID() != null) {
            return o.getOwnerUUID().equals(p.getUUID()) || PartyService.sameParty(p.getUUID(), o.getOwnerUUID());
        }
        return false;
    }

    /** monsters, and mobs that are currently hunting a player */
    public static boolean isHostile(Entity e) {
        if (e instanceof Enemy) return true;
        return e instanceof Mob m && m.getTarget() instanceof Player;
    }

    /** may an offensive skill of {@code p} damage {@code e}? */
    public static boolean canHurt(ServerPlayer p, Entity e) {
        if (!(e instanceof LivingEntity le) || e == p) return false;
        if (le.isRemoved() || !le.isAlive() || le.isDeadOrDying() || le.isSpectator() || le.isInvulnerable()) return false;
        if (e instanceof ArmorStand) return false;
        if (e instanceof Player other) {
            if (!FcConfig.SERVER.skillsHitPlayers.get()) return false;
            if (other.isCreative() || other.isSpectator()) return false;
            if (isPartyMember(p, other) && !FcConfig.SERVER.partyFriendlyFire.get()) return false;
            return p.canHarmPlayer(other);
        }
        if (isFriend(p, e) || isPet(e)) return false;
        if (e instanceof AbstractVillager) return false;
        if (e instanceof IronGolem g && g.isPlayerCreated()) return false;
        if (FcConfig.SERVER.skillsHitAllMobs.get()) return true;
        return isHostile(e);
    }

    /** a living thing the Acolyte's healing may target */
    public static boolean canHeal(ServerPlayer p, Entity e) {
        if (!(e instanceof LivingEntity le) || le.isRemoved() || !le.isAlive() || le.isSpectator()) return false;
        if (e instanceof Player) return true;
        if (e instanceof AbstractVillager || e instanceof IronGolem) return true;
        return isPet(e);
    }

    // ------------------------------------------------------------------ geometry

    private static Vec3 closestPoint(AABB bb, Vec3 v) {
        return new Vec3(Math.max(bb.minX, Math.min(v.x, bb.maxX)), Math.max(bb.minY, Math.min(v.y, bb.maxY)),
                Math.max(bb.minZ, Math.min(v.z, bb.maxZ)));
    }

    /** distance from the player's eyes to the nearest point of the entity's bounding box */
    public static double reach(ServerPlayer p, Entity e) {
        return closestPoint(e.getBoundingBox(), p.getEyePosition()).distanceTo(p.getEyePosition());
    }

    /** the horizontal part of the look direction; falls back to the body yaw when looking straight up or down */
    public static Vec3 flatLook(ServerPlayer p) {
        Vec3 l = p.getLookAngle();
        Vec3 f = new Vec3(l.x, 0.0, l.z);
        if (f.lengthSqr() < 1.0E-4) f = Vec3.directionFromRotation(0.0F, p.getYRot());
        return f.normalize();
    }

    /** victim faces away from the attacker (the attacker is behind it) */
    public static boolean isBehind(LivingEntity victim, Entity attacker, double dotLimit) {
        Vec3 v = victim.getViewVector(1.0F);
        Vec3 facing = new Vec3(v.x, 0.0, v.z);
        Vec3 to = new Vec3(attacker.getX() - victim.getX(), 0.0, attacker.getZ() - victim.getZ());
        if (facing.lengthSqr() < 1.0E-6 || to.lengthSqr() < 1.0E-6) return false;
        return facing.normalize().dot(to.normalize()) < dotLimit;
    }

    // ------------------------------------------------------------------ searches

    /** every valid target in a cone in front of the player, nearest first */
    public static List<LivingEntity> cone(ServerPlayer p, double range, double cosHalf) {
        return cone(p, range, cosHalf, e -> canHurt(p, e));
    }

    public static List<LivingEntity> cone(ServerPlayer p, double range, double cosHalf, Predicate<LivingEntity> filter) {
        ServerLevel level = p.serverLevel();
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(range + 1.0), filter)) {
            if (e == p) continue;
            AABB bb = e.getBoundingBox();
            double dist = closestPoint(bb, eye).distanceTo(eye);
            if (dist > range) continue;
            Vec3 to = bb.getCenter().subtract(eye);
            double len = to.length();
            if (dist > 1.0 && len > 1.0E-4 && to.scale(1.0 / len).dot(look) < cosHalf) continue;
            if (!p.hasLineOfSight(e)) continue;
            out.add(e);
        }
        out.sort(Comparator.comparingDouble(e -> e.distanceToSqr(p)));
        return out;
    }

    /** everything valid within a sphere around a point (line of sight is not required) */
    public static List<LivingEntity> around(ServerPlayer p, Vec3 center, double radius, Predicate<LivingEntity> filter) {
        ServerLevel level = p.serverLevel();
        AABB box = new AABB(center, center).inflate(radius);
        List<LivingEntity> out = new ArrayList<>();
        double r2 = radius * radius;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, filter)) {
            if (closestPoint(e.getBoundingBox(), center).distanceToSqr(center) <= r2) out.add(e);
        }
        out.sort(Comparator.comparingDouble(e -> e.distanceToSqr(center)));
        return out;
    }

    /**
     * The creature the player is looking at: a ray first, then a small aim assist (about 10 degrees), which makes
     * aiming on a touch screen forgiving. Blocks in between stop the search.
     */
    public static LivingEntity look(ServerPlayer p, double range, Predicate<LivingEntity> filter) {
        ServerLevel level = p.serverLevel();
        Vec3 eye = p.getEyePosition();
        Vec3 dir = p.getLookAngle();
        Vec3 end = eye.add(dir.scale(range));
        double maxDist = range;
        BlockHitResult bh = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (bh.getType() != HitResult.Type.MISS) {
            end = bh.getLocation();
            maxDist = eye.distanceTo(end);
        }
        AABB box = p.getBoundingBox().expandTowards(dir.scale(maxDist)).inflate(1.0);
        EntityHitResult er = ProjectileUtil.getEntityHitResult(level, p, eye, end, box,
                e -> e instanceof LivingEntity le && e != p && !e.isSpectator() && e.isPickable() && filter.test(le));
        if (er != null && er.getEntity() instanceof LivingEntity le) return le;

        LivingEntity best = null;
        double bestDot = 0.985;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(range), x -> x != p && filter.test(x))) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double len = to.length();
            if (len < 0.5 || len > maxDist + 1.0) continue;
            double dot = to.scale(1.0 / len).dot(dir);
            if (dot > bestDot && p.hasLineOfSight(e)) {
                bestDot = dot;
                best = e;
            }
        }
        return best;
    }
}
