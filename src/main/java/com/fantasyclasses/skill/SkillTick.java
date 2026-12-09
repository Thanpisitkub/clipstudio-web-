package com.fantasyclasses.skill;

import com.fantasyclasses.FantasyClasses;
import com.fantasyclasses.core.ClassType;
import com.fantasyclasses.core.Tuning;
import com.fantasyclasses.data.PlayerClassData;
import com.fantasyclasses.server.Kits;
import com.fantasyclasses.server.Msg;
import com.fantasyclasses.server.StatApplier;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.monster.SpellcasterIllager;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** The per-tick work of the passives: standing still (Meikyo Shisui), the katana speed and Mana Sense. */
public final class SkillTick {
    private static int errors;

    private SkillTick() {}

    public static void tick(MinecraftServer server) {
        long t = server.getTickCount();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            try {
                one(p, t);
            } catch (Throwable ex) {
                if (errors++ < 5) FantasyClasses.LOGGER.error("Passive tick failed for {}", p.getGameProfile().getName(), ex);
            }
        }
    }

    private static void one(ServerPlayer p, long t) {
        PlayerClassData d = Passives.data(p);
        if (d == null) {
            if ((t + p.getId()) % 40 == 0) dropBlade(p);
            return;
        }
        PState st = PState.of(p.getUUID());
        trackStill(p, st);
        if ((t + p.getId()) % Tuning.SENSE_PERIOD_TICKS != 0) return;
        ClassType c = d.classType();
        if (c == ClassType.SAMURAI) blade(p);
        else dropBlade(p);
        if (c == ClassType.MAGE) manaSense(p, st, t);
    }

    // ------------------------------------------------------------------ standing still

    private static void trackStill(ServerPlayer p, PState st) {
        if (!st.hasLast) {
            st.lastX = p.getX();
            st.lastY = p.getY();
            st.lastZ = p.getZ();
            st.hasLast = true;
            st.stillTicks = 0;
            return;
        }
        double dx = p.getX() - st.lastX;
        double dy = p.getY() - st.lastY;
        double dz = p.getZ() - st.lastZ;
        boolean still = dx * dx + dz * dz < 1.0E-4 && Math.abs(dy) < 0.02 && !p.isFallFlying() && !p.isPassenger();
        st.stillTicks = still ? Math.min(st.stillTicks + 1, 1000) : 0;
        st.lastX = p.getX();
        st.lastY = p.getY();
        st.lastZ = p.getZ();
    }

    // ------------------------------------------------------------------ Way of the Blade

    private static void blade(ServerPlayer p) {
        boolean katana = Kits.isKatana(p.getMainHandItem());
        StatApplier.set(p, Attributes.ATTACK_SPEED, StatApplier.BLADE_SPEED_ID, "Way of the Blade",
                katana ? Tuning.BLADE_ATTACK_SPEED : 0.0, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    private static void dropBlade(ServerPlayer p) {
        AttributeInstance inst = p.getAttribute(Attributes.ATTACK_SPEED);
        if (inst != null && inst.getModifier(StatApplier.BLADE_SPEED_ID) != null) inst.removeModifier(StatApplier.BLADE_SPEED_ID);
    }

    // ------------------------------------------------------------------ Mana Sense

    /** a creature that carries magic: casters, spirits and the other beings the mage can feel */
    static boolean isMagical(LivingEntity e) {
        if (e instanceof Witch || e instanceof SpellcasterIllager || e instanceof Vex || e instanceof Blaze || e instanceof Ghast
                || e instanceof Shulker || e instanceof Allay || e instanceof WitherBoss || e instanceof EnderDragon
                || e instanceof Warden) {
            return true;
        }
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
        if (id == null || "minecraft".equals(id.getNamespace())) return false;
        String p = id.getPath();
        return p.contains("wizard") || p.contains("mage") || p.contains("warlock") || p.contains("sorcer") || p.contains("lich")
                || p.contains("witch") || p.contains("wisp") || p.contains("elemental") || p.contains("spirit");
    }

    private static void manaSense(ServerPlayer p, PState st, long t) {
        ServerLevel l = p.serverLevel();
        double r = Tuning.MANA_SENSE_RADIUS;
        double r2 = r * r;
        AABB box = p.getBoundingBox().inflate(r);
        List<LivingEntity> found = l.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != p && e.isAlive() && e.distanceToSqr(p) <= r2 && isMagical(e));
        Set<UUID> now = new HashSet<>();
        LivingEntity warn = null;
        for (LivingEntity e : found) {
            now.add(e.getUUID());
            Vec3 c = e.getBoundingBox().getCenter();
            double sx = Math.max(0.2, e.getBbWidth() * 0.4);
            double sy = Math.max(0.3, e.getBbHeight() * 0.4);
            l.sendParticles(p, ParticleTypes.WITCH, false, c.x, c.y, c.z, 3, sx, sy, sx, 0.02);
            l.sendParticles(p, ParticleTypes.ENCHANT, false, c.x, c.y, c.z, 4, sx, sy, sx, 0.5);
            if (warn == null && Targeting.isHostile(e) && !st.sensed.contains(e.getUUID())) warn = e;
        }
        List<ItemEntity> items = l.getEntitiesOfClass(ItemEntity.class, box,
                i -> i.distanceToSqr(p) <= r2 && (i.getItem().isEnchanted() || i.getItem().is(Items.ENCHANTED_BOOK)));
        for (ItemEntity it : items) {
            l.sendParticles(p, ParticleTypes.ENCHANT, false, it.getX(), it.getY() + 0.3, it.getZ(), 3, 0.25, 0.3, 0.25, 0.4);
        }
        st.sensed.clear();
        st.sensed.addAll(now);
        if (warn != null && t >= st.senseWarnAt) {
            st.senseWarnAt = t + Tuning.SENSE_WARN_COOLDOWN_TICKS;
            Msg.action(p, "msg.sense.warn", "#" + warn.getType().getDescriptionId());
        }
    }
}
