package com.fantasyclasses.skill;

import com.fantasyclasses.core.Leveling;
import com.fantasyclasses.core.Tuning;
import com.fantasyclasses.party.PartyService;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** Apprentice Mage: Firebolt, Mana Shield, Luminescence (no mana - only cooldowns). */
public final class MageSkills {
    private MageSkills() {}

    public static boolean firebolt(Ctx c) {
        c.p.swing(InteractionHand.MAIN_HAND, true);
        Proj.firebolt(c);
        return true;
    }

    public static boolean manaShield(Ctx c) {
        ServerPlayer p = c.p;
        int amp = Leveling.tier(c.lv()) >= 2 ? 1 : 0;
        p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, Tuning.MANA_SHIELD_TICKS, amp, false, true, true));
        Fx.rune(c.level, p.position(), 0.35F, 0.60F, 1.00F);
        Fx.burst(c.level, ParticleTypes.ENCHANT, p, 28, 0.6, 0.6);
        Fx.sound(p, SoundEvents.BEACON_ACTIVATE, 0.8F, 1.6F);
        return true;
    }

    public static boolean luminescence(Ctx c) {
        ServerPlayer p = c.p;
        PState st = c.state();
        st.luminUntil = c.tick + Tuning.LUMINESCENCE_TICKS;
        Fx.burst(c.level, ParticleTypes.END_ROD, p, 16, 0.5, 0.08);
        Fx.sound(p, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0F, 1.2F);
        if (!st.luminRunning) {
            st.luminRunning = true;
            UUID id = p.getUUID();
            int[] age = {0};
            Sched.add(server -> orbTick(server, id, age));
        }
        return true;
    }

    /** the floating light orb: particles next to the shoulder + Night Vision for the caster and nearby party members */
    private static boolean orbTick(MinecraftServer server, UUID id, int[] age) {
        ServerPlayer p = Sched.player(server, id);
        PState st = PState.peek(id);
        if (st == null) return false;
        if (p == null || !p.isAlive() || server.getTickCount() >= st.luminUntil) {
            st.luminRunning = false;
            if (p != null) endNightVision(p);
            return false;
        }
        ServerLevel l = p.serverLevel();
        double t = age[0] * 0.13;
        Vec3 look = Targeting.flatLook(p);
        Vec3 right = new Vec3(-look.z, 0, look.x);
        Vec3 orb = p.position().add(0, 2.15 + Math.sin(t) * 0.08, 0).add(right.scale(-0.55)).add(look.scale(-0.1));
        if (age[0] % 2 == 0) l.sendParticles(ParticleTypes.END_ROD, orb.x, orb.y, orb.z, 1, 0.02, 0.02, 0.02, 0.0);
        if (age[0] % 6 == 0) l.sendParticles(ParticleTypes.ELECTRIC_SPARK, orb.x, orb.y, orb.z, 1, 0.12, 0.12, 0.12, 0.0);
        if (age[0] % 20 == 0) {
            double r2 = Tuning.LUMINESCENCE_PARTY_RADIUS * Tuning.LUMINESCENCE_PARTY_RADIUS;
            for (ServerPlayer m : PartyService.onlineMembers(p)) {
                if (m == p || (m.level() == p.level() && m.distanceToSqr(p) <= r2)) {
                    m.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 320, 0, true, false, true));
                }
            }
        }
        age[0]++;
        return true;
    }

    /** removes only the Night Vision that this skill gave (it is marked "ambient") */
    private static void endNightVision(ServerPlayer p) {
        for (ServerPlayer m : PartyService.onlineMembers(p)) {
            MobEffectInstance e = m.getEffect(MobEffects.NIGHT_VISION);
            if (e != null && e.isAmbient()) m.removeEffect(MobEffects.NIGHT_VISION);
        }
    }
}
