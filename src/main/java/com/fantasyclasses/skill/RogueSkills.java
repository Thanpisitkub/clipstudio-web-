package com.fantasyclasses.skill;

import com.fantasyclasses.core.Tuning;
import com.fantasyclasses.registry.ModEffects;
import com.fantasyclasses.server.Msg;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Rogue / Street Thief: Backstab, Lockpicking, Smoke Bomb. */
public final class RogueSkills {
    private RogueSkills() {}

    // ------------------------------------------------------------------ Backstab

    public static boolean backstab(Ctx c) {
        ServerPlayer p = c.p;
        List<LivingEntity> list = Targeting.cone(p, Tuning.BACKSTAB_RANGE, Tuning.BACKSTAB_CONE_COS);
        if (list.isEmpty()) {
            Msg.action(p, "msg.skill.no_target");
            return false;
        }
        LivingEntity t = list.get(0);
        boolean behind = Targeting.isBehind(t, p, Tuning.BACKSTAB_BEHIND_DOT);
        boolean unaware = t instanceof Mob m ? m.getTarget() != p : t.isSleeping();
        boolean advantage = behind || unaware;
        double mult = advantage ? Tuning.BACKSTAB_MULT_SNEAK : Tuning.BACKSTAB_MULT_NORMAL;
        double dmg = (Tuning.BACKSTAB_DAMAGE + Dmg.weaponBonus(p) * 0.5) * mult * c.physScale();

        // a short lunge towards the target
        double dx = t.getX() - p.getX(), dz = t.getZ() - p.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        if (dist > 1.8) {
            double k = Math.min(0.9, (dist - 1.2) * 0.5) / dist;
            p.setDeltaMovement(dx * k, Math.max(p.getDeltaMovement().y, 0.1), dz * k);
            p.hurtMarked = true;
        }
        p.swing(InteractionHand.MAIN_HAND, true);

        boolean ok = Dmg.hit(p, t, dmg, Dmg.Kind.PHYSICAL, null);
        if (ok) {
            if (p.getRandom().nextDouble() < Tuning.BACKSTAB_BLEED_CHANCE && t.isAlive()) {
                t.addEffect(new MobEffectInstance(ModEffects.BLEED.get(), Tuning.BLEED_TICKS, 0));
            }
            Fx.burst(c.level, ParticleTypes.CRIT, t, 12, 0.35, 0.3);
            Fx.burst(c.level, ParticleTypes.DAMAGE_INDICATOR, t, 3, 0.3, 0.1);
            Fx.sound(p, advantage ? SoundEvents.PLAYER_ATTACK_CRIT : SoundEvents.PLAYER_ATTACK_STRONG, 1.0F, 1.0F);
            if (advantage) Msg.action(p, "msg.backstab.advantage", Msg.num(mult));
            c.exp(1.5);
        }
        return true;
    }

    // ------------------------------------------------------------------ Lockpicking

    public static boolean lockpicking(Ctx c) {
        ServerPlayer p = c.p;
        ServerLevel l = c.level;
        HitResult hr = p.pick(Tuning.LOCKPICK_RANGE, 1.0F, false);
        if (!(hr instanceof BlockHitResult bhr) || hr.getType() != HitResult.Type.BLOCK) {
            Msg.action(p, "msg.lockpick.nothing");
            return false;
        }
        BlockPos pos = bhr.getBlockPos();
        BlockState st = l.getBlockState(pos);
        Block b = st.getBlock();

        if (b == Blocks.IRON_DOOR && b instanceof DoorBlock door) {
            door.setOpen(p, l, st, pos, !door.isOpen(st));
            done(c, pos, "msg.lockpick.door");
            return true;
        }
        if (b == Blocks.IRON_TRAPDOOR) {
            boolean open = st.getValue(TrapDoorBlock.OPEN);
            l.setBlock(pos, st.setValue(TrapDoorBlock.OPEN, !open), 2);
            if (st.getValue(TrapDoorBlock.WATERLOGGED)) l.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(l));
            l.playSound(null, pos, !open ? SoundEvents.IRON_TRAPDOOR_OPEN : SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 1.0F,
                    l.random.nextFloat() * 0.1F + 0.9F);
            l.gameEvent(p, !open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
            done(c, pos, "msg.lockpick.door");
            return true;
        }
        BlockEntity be = l.getBlockEntity(pos);
        if (be instanceof BaseContainerBlockEntity) {
            boolean any = unlock(l, be);
            if (b instanceof ChestBlock && st.hasProperty(ChestBlock.TYPE) && st.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
                BlockEntity other = l.getBlockEntity(pos.relative(ChestBlock.getConnectedDirection(st)));
                if (other instanceof BaseContainerBlockEntity) any |= unlock(l, other);
            }
            if (any) {
                done(c, pos, "msg.lockpick.opened");
                return true;
            }
            Msg.action(p, "msg.lockpick.not_locked");
            return false;
        }
        Msg.action(p, "msg.lockpick.nothing");
        return false;
    }

    /** removes the "Lock" key of a container (what a name-tagged key would otherwise be needed for) */
    private static boolean unlock(ServerLevel l, BlockEntity be) {
        CompoundTag tag = be.saveWithoutMetadata();
        if (!tag.contains("Lock", Tag.TAG_STRING) || tag.getString("Lock").isEmpty()) return false;
        tag.remove("Lock");
        be.load(tag);
        be.setChanged();
        BlockState s = be.getBlockState();
        l.sendBlockUpdated(be.getBlockPos(), s, s, 3);
        return true;
    }

    private static void done(Ctx c, BlockPos pos, String msg) {
        c.p.swing(InteractionHand.MAIN_HAND, true);
        Vec3 at = Vec3.atCenterOf(pos);
        Fx.particles(c.level, ParticleTypes.CRIT, at, 8, 0.3, 0.3, 0.3, 0.05);
        Fx.sound(c.level, at, SoundEvents.TRIPWIRE_CLICK_ON, 0.8F, 1.4F);
        Msg.action(c.p, msg);
        c.exp(1.0);
    }

    // ------------------------------------------------------------------ Smoke Bomb

    public static boolean smokeBomb(Ctx c) {
        c.p.swing(InteractionHand.MAIN_HAND, true);
        Proj.smokeBomb(c);
        return true;
    }
}
