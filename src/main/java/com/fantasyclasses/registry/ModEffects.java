package com.fantasyclasses.registry;

import com.fantasyclasses.FantasyClasses;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Custom effects: Bleed (damage over time) and Blessing (Acolyte buff). */
public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, FantasyClasses.MODID);

    public static final RegistryObject<MobEffect> BLEED = EFFECTS.register("bleed", Bleed::new);
    public static final RegistryObject<MobEffect> BLESSING = EFFECTS.register("blessing", Blessing::new);

    private ModEffects() {}

    public static void register(IEventBus bus) { EFFECTS.register(bus); }

    /** 1 damage about every 1.25 s while bleeding. */
    public static final class Bleed extends MobEffect {
        Bleed() { super(MobEffectCategory.HARMFUL, 0x9B1B1B); }

        @Override
        public void applyEffectTick(LivingEntity living, int amplifier) {
            if (living.level().isClientSide) return;
            DamageSource src = living.damageSources().generic();
            living.hurt(src, 1.0F);
        }

        @Override
        public boolean isDurationEffectTick(int duration, int amplifier) {
            int period = 25 >> Math.min(amplifier, 4);
            return period <= 0 || duration % period == 0;
        }
    }

    /** Blessing: a little attack speed and luck. The crit bonus is applied in {@code Passives}. */
    public static final class Blessing extends MobEffect {
        Blessing() {
            super(MobEffectCategory.BENEFICIAL, 0xF2D56B);
            addAttributeModifier(Attributes.ATTACK_SPEED, "5b0e6f7a-6a3a-4f6e-9b0c-1d2f3a4b5c01", 0.06, AttributeModifier.Operation.MULTIPLY_TOTAL);
            addAttributeModifier(Attributes.LUCK, "5b0e6f7a-6a3a-4f6e-9b0c-1d2f3a4b5c02", 1.0, AttributeModifier.Operation.ADDITION);
        }
    }
}
