package com.fantasyclasses.skill;

import com.fantasyclasses.core.Tuning;
import com.fantasyclasses.party.PartyService;
import com.fantasyclasses.registry.ModEffects;
import com.fantasyclasses.server.Msg;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Acolyte / Novice Cleric: Minor Heal, Purify, Blessing. */
public final class AcolyteSkills {
    private AcolyteSkills() {}

    /** the caster plus the online party members that are close enough */
    private static List<ServerPlayer> nearbyAllies(ServerPlayer p, double radius) {
        List<ServerPlayer> out = new ArrayList<>();
        double r2 = radius * radius;
        for (ServerPlayer m : PartyService.onlineMembers(p)) {
            if (m == p || (m.isAlive() && !m.isSpectator() && m.level() == p.level() && m.distanceToSqr(p) <= r2)) out.add(m);
        }
        return out;
    }

    // ------------------------------------------------------------------ Minor Heal

    public static boolean minorHeal(Ctx c) {
        ServerPlayer p = c.p;
        LivingEntity t = Targeting.look(p, Tuning.MINOR_HEAL_RANGE, e -> e != p && Targeting.canHeal(p, e));
        if (t == null) t = p;
        boolean bleeding = t.hasEffect(ModEffects.BLEED.get());
        if (t.getHealth() >= t.getMaxHealth() - 0.01F && !bleeding) {
            Msg.action(p, "msg.skill.nothing_to_heal");
            return false;
        }
        float before = t.getHealth();
        t.heal((float) (Tuning.MINOR_HEAL_AMOUNT * c.healScale()));
        t.removeEffect(ModEffects.BLEED.get());
        float healed = t.getHealth() - before;

        p.swing(InteractionHand.MAIN_HAND, true);
        Vec3 at = t.position();
        Fx.burst(c.level, ParticleTypes.HEART, t, 5, 0.5, 0.0);
        Fx.burst(c.level, ParticleTypes.HAPPY_VILLAGER, t, 10, 0.5, 0.0);
        Fx.rune(c.level, at, 1.0F, 0.85F, 0.35F);
        if (t != p) Fx.line(c.level, ParticleTypes.END_ROD, p.getEyePosition().add(0, -0.3, 0), t.getBoundingBox().getCenter(), 0.7);
        Fx.sound(c.level, at, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.0F);
        if (t instanceof ServerPlayer tp && tp != p) Msg.action(tp, "msg.heal.received", p.getGameProfile().getName(), Msg.num(healed));
        if (healed > 0.5F) c.exp(Math.min(4.0, healed * Tuning.HEAL_EXP_PER_HP));
        return true;
    }

    // ------------------------------------------------------------------ Purify

    public static boolean purify(Ctx c) {
        ServerPlayer p = c.p;
        int cleansed = 0;
        for (ServerPlayer m : nearbyAllies(p, Tuning.PURIFY_RADIUS)) {
            int removed = 0;
            for (MobEffectInstance inst : new ArrayList<>(m.getActiveEffects())) {
                MobEffect e = inst.getEffect();
                if (e.getCategory() == MobEffectCategory.HARMFUL) {
                    m.removeEffect(e);
                    removed++;
                }
            }
            if (removed > 0) {
                cleansed++;
                Fx.burst(c.level, ParticleTypes.HAPPY_VILLAGER, m, 12, 0.5, 0.0);
                Fx.burst(c.level, ParticleTypes.END_ROD, m, 8, 0.4, 0.05);
                if (m != p) Msg.action(m, "msg.purify.received", p.getGameProfile().getName());
            }
        }
        if (cleansed == 0) {
            Msg.action(p, "msg.skill.nothing_to_cleanse");
            return false;
        }
        p.swing(InteractionHand.MAIN_HAND, true);
        Fx.rune(c.level, p.position(), 1.0F, 1.0F, 0.9F);
        Fx.ring(c.level, ParticleTypes.END_ROD, p.position(), Tuning.PURIFY_RADIUS * 0.6, 24, 0.3);
        Fx.sound(p, SoundEvents.BEACON_POWER_SELECT, 1.0F, 1.4F);
        c.exp(Math.min(3, cleansed) * 1.5);
        return true;
    }

    // ------------------------------------------------------------------ Blessing

    public static boolean blessing(Ctx c) {
        ServerPlayer p = c.p;
        List<ServerPlayer> targets = nearbyAllies(p, Tuning.BLESSING_RADIUS);
        for (ServerPlayer m : targets) {
            m.addEffect(new MobEffectInstance(ModEffects.BLESSING.get(), Tuning.BLESSING_TICKS, 0, false, true, true));
            Fx.burst(c.level, ParticleTypes.TOTEM_OF_UNDYING, m, 10, 0.5, 0.2);
            if (m != p) Msg.action(m, "msg.blessing.received", p.getGameProfile().getName());
        }
        p.swing(InteractionHand.MAIN_HAND, true);
        Fx.rune(c.level, p.position(), 1.0F, 0.9F, 0.4F);
        Fx.ring(c.level, ParticleTypes.END_ROD, p.position(), Tuning.BLESSING_RADIUS * 0.5, 28, 0.4);
        Fx.sound(p, SoundEvents.BEACON_ACTIVATE, 1.0F, 1.3F);
        c.exp(2.0 + Math.min(3, targets.size() - 1));
        return true;
    }
}
