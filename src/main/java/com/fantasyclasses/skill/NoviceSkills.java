package com.fantasyclasses.skill;

import com.fantasyclasses.core.StatMath;
import com.fantasyclasses.core.Tuning;
import com.fantasyclasses.registry.ModEffects;
import com.fantasyclasses.server.Msg;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;

import java.util.ArrayList;
import java.util.List;

/** Novice Adventurer: Basic Slash, First Aid, Inspect. */
public final class NoviceSkills {
    private NoviceSkills() {}

    // ------------------------------------------------------------------ Basic Slash

    public static boolean basicSlash(Ctx c) {
        ServerPlayer p = c.p;
        ServerLevel l = c.level;
        ItemStack held = p.getMainHandItem();
        double base = Dmg.weaponDamage(p);
        double scale = c.physScale();
        List<LivingEntity> targets = Targeting.cone(p, Tuning.BASIC_SLASH_RANGE, Tuning.BASIC_SLASH_ARC_COS);

        p.swing(InteractionHand.MAIN_HAND, true);
        Vec3 at = p.getEyePosition().add(p.getLookAngle().scale(1.6));
        Fx.particles(l, ParticleTypes.SWEEP_ATTACK, at, 1, 0, 0, 0, 0);
        Fx.sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 1.0F);

        int hits = 0;
        int fire = EnchantmentHelper.getFireAspect(p);
        for (LivingEntity t : targets) {
            if (hits >= 6) break;
            double enchant = EnchantmentHelper.getDamageBonus(held, t.getMobType());
            if (Dmg.hit(p, t, (base + enchant) * scale, Dmg.Kind.PHYSICAL, null)) {
                hits++;
                if (fire > 0 && !t.isOnFire()) t.setSecondsOnFire(fire * 4);
            }
        }
        if (hits > 0) c.exp(1.0);
        return true;
    }

    // ------------------------------------------------------------------ First Aid

    public static boolean firstAid(Ctx c) {
        ServerPlayer p = c.p;
        boolean sick = p.hasEffect(ModEffects.BLEED.get()) || p.hasEffect(MobEffects.POISON);
        if (p.getHealth() >= p.getMaxHealth() - 0.01F && !sick) {
            Msg.action(p, "msg.skill.nothing_to_heal");
            return false;
        }
        float before = p.getHealth();
        p.heal((float) (Tuning.FIRST_AID_HEAL * c.healScale()));
        p.removeEffect(ModEffects.BLEED.get());
        p.removeEffect(MobEffects.POISON);
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, Tuning.FIRST_AID_REGEN_TICKS, 0, false, true, true));
        Fx.burst(c.level, ParticleTypes.HEART, p, 4, 0.5, 0.0);
        Fx.burst(c.level, ParticleTypes.HAPPY_VILLAGER, p, 6, 0.5, 0.0);
        Fx.sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.3F);
        float healed = p.getHealth() - before;
        if (healed > 0.5F) c.exp(Math.min(3.0, healed * Tuning.HEAL_EXP_PER_HP));
        return true;
    }

    // ------------------------------------------------------------------ Inspect

    public static boolean inspect(Ctx c) {
        ServerPlayer p = c.p;
        LivingEntity t = Targeting.look(p, Tuning.INSPECT_RANGE, e -> true);
        if (t != null) {
            inspectCreature(c, t);
            Fx.burst(c.level, ParticleTypes.ENCHANT, t, 10, 0.5, 0.4);
            Fx.sound(p, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.6F, 1.6F);
            c.exp(1.0);
            return true;
        }
        ItemStack held = p.getMainHandItem();
        if (held.isEmpty()) {
            Msg.action(p, "msg.inspect.nothing");
            return false;
        }
        inspectItem(c, held);
        Fx.sound(p, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.6F, 1.6F);
        return true;
    }

    private static double attr(LivingEntity e, Attribute a) {
        return e.getAttributes().hasAttribute(a) ? e.getAttributeValue(a) : 0.0;
    }

    private static void inspectCreature(Ctx c, LivingEntity t) {
        ServerPlayer p = c.p;
        String name;
        if (t instanceof Player pl) name = pl.getGameProfile().getName();
        else if (t.hasCustomName()) name = t.getCustomName().getString();
        else name = "#" + t.getType().getDescriptionId();

        double attack = attr(t, Attributes.ATTACK_DAMAGE);
        int threat = StatMath.threatLevel(t.getMaxHealth(), attack, p.getMaxHealth());
        List<String> traits = new ArrayList<>();
        MobType mt = t.getMobType();
        if (mt == MobType.UNDEAD) traits.add("@trait.undead");
        if (mt == MobType.ARTHROPOD) traits.add("@trait.arthropod");
        if (mt == MobType.ILLAGER) traits.add("@trait.illager");
        if (mt == MobType.WATER) traits.add("@trait.water");
        if (t.fireImmune()) traits.add("@trait.fire_immune");
        if (t.getType().is(Tags.EntityTypes.BOSSES)) traits.add("@trait.boss");
        if (t instanceof Creeper) traits.add("@trait.explosive");
        if (t instanceof RangedAttackMob) traits.add("@trait.ranged");
        if (t instanceof OwnableEntity o && o.getOwnerUUID() != null) traits.add("@trait.tamed");
        if (t instanceof Player) traits.add("@trait.player");
        String traitText = traits.isEmpty() ? "@trait.none" : "@" + String.join("|", traits.stream().map(s -> s.substring(1)).toList());

        Msg.chat(p, "msg.inspect.mob", name, Msg.num(t.getHealth()), Msg.num(t.getMaxHealth()), Msg.num(t.getArmorValue()),
                Msg.num(attack), "@threat." + threat, traitText);
    }

    private static void inspectItem(Ctx c, ItemStack s) {
        ServerPlayer p = c.p;
        String name = s.hasCustomHoverName() ? s.getHoverName().getString() : "#" + s.getDescriptionId();
        double dmg = 0.0;
        for (AttributeModifier m : s.getAttributeModifiers(EquipmentSlot.MAINHAND).get(Attributes.ATTACK_DAMAGE)) {
            if (m.getOperation() == AttributeModifier.Operation.ADDITION) dmg += m.getAmount();
        }
        if (dmg > 0.0) dmg += 1.0; // the player's own base damage
        String durability = s.isDamageableItem() ? (s.getMaxDamage() - s.getDamageValue()) + "/" + s.getMaxDamage() : "-";
        int enchants = s.getEnchantmentTags().size();
        Msg.chat(p, "msg.inspect.item", name, Msg.num(dmg), durability, enchants);
    }
}
