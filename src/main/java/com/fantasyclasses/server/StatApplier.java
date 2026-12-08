package com.fantasyclasses.server;

import com.fantasyclasses.config.FcConfig;
import com.fantasyclasses.core.ClassType;
import com.fantasyclasses.core.StatMath;
import com.fantasyclasses.data.PlayerClassData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.UUID;

/** Applies the mild class stat modifiers as transient attribute modifiers (re-applied on login / respawn / level up). */
public final class StatApplier {
    public static final UUID HEALTH_ID = UUID.fromString("7d9d3c1a-1f4e-4b6a-8f0e-0a1b2c3d4e01");
    public static final UUID SPEED_ID = UUID.fromString("7d9d3c1a-1f4e-4b6a-8f0e-0a1b2c3d4e02");
    public static final UUID ATTACK_SPEED_ID = UUID.fromString("7d9d3c1a-1f4e-4b6a-8f0e-0a1b2c3d4e03");
    public static final UUID BLADE_SPEED_ID = UUID.fromString("7d9d3c1a-1f4e-4b6a-8f0e-0a1b2c3d4e04");

    private StatApplier() {}

    public static void apply(ServerPlayer p) {
        PlayerClassData d = ClassManager.get(p);
        ClassType c = d.classType();
        set(p, Attributes.MAX_HEALTH, HEALTH_ID, "Fantasy class health", 0, AttributeModifier.Operation.ADDITION);
        set(p, Attributes.MOVEMENT_SPEED, SPEED_ID, "Fantasy class agility", 0, AttributeModifier.Operation.MULTIPLY_TOTAL);
        set(p, Attributes.ATTACK_SPEED, ATTACK_SPEED_ID, "Fantasy class agility", 0, AttributeModifier.Operation.MULTIPLY_TOTAL);
        if (c != null) {
            double agi = c.stat(StatMath.AGI, d.level);
            double vit = c.stat(StatMath.VIT, d.level);
            if (FcConfig.SERVER.applyClassHealth.get()) {
                set(p, Attributes.MAX_HEALTH, HEALTH_ID, "Fantasy class health", StatMath.maxHealthDelta(c, d.level, vit), AttributeModifier.Operation.ADDITION);
            }
            set(p, Attributes.MOVEMENT_SPEED, SPEED_ID, "Fantasy class agility", StatMath.moveSpeedBonus(agi), AttributeModifier.Operation.MULTIPLY_TOTAL);
            set(p, Attributes.ATTACK_SPEED, ATTACK_SPEED_ID, "Fantasy class agility", StatMath.attackSpeedBonus(agi), AttributeModifier.Operation.MULTIPLY_TOTAL);
        }
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    /** removes every modifier this mod added (used when the class is reset) */
    public static void clear(ServerPlayer p) {
        set(p, Attributes.MAX_HEALTH, HEALTH_ID, "", 0, AttributeModifier.Operation.ADDITION);
        set(p, Attributes.MOVEMENT_SPEED, SPEED_ID, "", 0, AttributeModifier.Operation.MULTIPLY_TOTAL);
        set(p, Attributes.ATTACK_SPEED, ATTACK_SPEED_ID, "", 0, AttributeModifier.Operation.MULTIPLY_TOTAL);
        set(p, Attributes.ATTACK_SPEED, BLADE_SPEED_ID, "", 0, AttributeModifier.Operation.MULTIPLY_TOTAL);
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    public static void set(ServerPlayer p, Attribute attr, UUID id, String name, double amount, AttributeModifier.Operation op) {
        AttributeInstance inst = p.getAttribute(attr);
        if (inst == null) return;
        AttributeModifier old = inst.getModifier(id);
        if (old != null) {
            if (Math.abs(old.getAmount() - amount) < 1.0E-9 && old.getOperation() == op && amount != 0) return;
            inst.removeModifier(id);
        }
        if (Math.abs(amount) > 1.0E-9) inst.addTransientModifier(new AttributeModifier(id, name, amount, op));
    }
}
