package com.fantasyclasses.skill;

import com.fantasyclasses.registry.ModParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Server side visual / sound helpers (everything is sent to nearby clients with vanilla particle packets). */
public final class Fx {
    private Fx() {}

    public static void particles(ServerLevel l, ParticleOptions o, Vec3 p, int count, double dx, double dy, double dz, double speed) {
        if (l == null) return;
        l.sendParticles(o, p.x, p.y, p.z, count, dx, dy, dz, speed);
    }

    public static void burst(ServerLevel l, ParticleOptions o, Entity e, int count, double spread, double speed) {
        if (l == null || e == null) return;
        l.sendParticles(o, e.getX(), e.getY() + e.getBbHeight() * 0.5, e.getZ(), count, spread, spread, spread, speed);
    }

    public static void sound(ServerLevel l, Vec3 p, SoundEvent s, float vol, float pitch) {
        if (l == null || s == null) return;
        l.playSound(null, p.x, p.y, p.z, s, SoundSource.PLAYERS, vol, pitch);
    }

    public static void sound(Entity e, SoundEvent s, float vol, float pitch) {
        if (e == null || !(e.level() instanceof ServerLevel l)) return;
        sound(l, e.position(), s, vol, pitch);
    }

    /** horizontal ring of particles */
    public static void ring(ServerLevel l, ParticleOptions o, Vec3 center, double radius, int points, double yOffset) {
        if (l == null) return;
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2 * i / points;
            l.sendParticles(o, center.x + Math.cos(a) * radius, center.y + yOffset, center.z + Math.sin(a) * radius, 1, 0, 0, 0, 0);
        }
    }

    /** straight line of particles */
    public static void line(ServerLevel l, ParticleOptions o, Vec3 a, Vec3 b, double step) {
        if (l == null) return;
        Vec3 d = b.subtract(a);
        double len = d.length();
        if (len < 1.0E-4) return;
        Vec3 dir = d.scale(1.0 / len);
        int n = (int) Math.min(200, Math.floor(len / Math.max(0.1, step)));
        for (int i = 0; i <= n; i++) {
            Vec3 p = a.add(dir.scale(i * step));
            l.sendParticles(o, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
    }

    /** custom flat ground circle; r,g,b in 0..1 are carried in the particle velocity (count = 0 trick) */
    public static void rune(ServerLevel l, Vec3 pos, float r, float g, float b) {
        if (l == null) return;
        l.sendParticles(ModParticles.RUNE_CIRCLE.get(), pos.x, pos.y + 0.05, pos.z, 0, r, g, b, 1.0);
    }

    /** custom crescent wave; (dx,dy,dz) is the direction of travel */
    public static void slashWave(ServerLevel l, Vec3 pos, Vec3 dir) {
        if (l == null) return;
        Vec3 n = dir.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : dir.normalize();
        l.sendParticles(ModParticles.SLASH_WAVE.get(), pos.x, pos.y, pos.z, 0, n.x, n.y, n.z, 1.0);
    }
}
