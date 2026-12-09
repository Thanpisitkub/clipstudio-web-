package com.fantasyclasses.skill;

import com.fantasyclasses.FantasyClasses;
import com.fantasyclasses.core.ClassType;
import com.fantasyclasses.core.SkillType;
import com.fantasyclasses.data.PlayerClassData;
import com.fantasyclasses.server.ClassManager;
import com.fantasyclasses.server.Msg;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Entry point for every skill use (from the key packet or from a command). All the checks are done here on the
 * server - class, unlock level, cooldown, alive - so a modified client cannot cast what it should not.
 */
public final class SkillExec {
    private SkillExec() {}

    public static void use(ServerPlayer p, int slot) {
        try {
            useInner(p, slot);
        } catch (Throwable t) {
            FantasyClasses.LOGGER.error("Skill failed for {}", p.getGameProfile().getName(), t);
        }
    }

    private static void useInner(ServerPlayer p, int slot) {
        MinecraftServer server = p.getServer();
        if (server == null || p.level().isClientSide) return;
        if (p.isSpectator() || !p.isAlive() || p.isRemoved()) return;
        PlayerClassData d = ClassManager.get(p);
        ClassType c = d.classType();
        if (c == null) {
            Msg.action(p, "msg.skill.no_class");
            return;
        }
        SkillType s = c.activeAt(slot);
        if (s == null) return;
        if (!ClassManager.unlocked(d, s)) {
            Msg.action(p, "msg.skill.locked", "@" + s.nameKey(), s.unlock);
            return;
        }
        long now = ClassManager.now(server);
        int left = ClassManager.cooldownLeft(d, s, now);
        if (left > 0) {
            Msg.action(p, "msg.skill.cooldown", "@" + s.nameKey(), Msg.num(left / 20.0));
            return;
        }
        PState st = PState.of(p.getUUID());
        if (st.castLockUntil > server.getTickCount()) return;

        Ctx cx = new Ctx(p, d, s);
        boolean consumed = dispatch(cx);
        if (consumed) ClassManager.setCooldown(p, d, s, ClassManager.effectiveCooldownTicks(d, s));
    }

    private static boolean dispatch(Ctx c) {
        switch (c.s) {
            case BASIC_SLASH: return NoviceSkills.basicSlash(c);
            case FIRST_AID: return NoviceSkills.firstAid(c);
            case INSPECT: return NoviceSkills.inspect(c);
            case FIREBOLT: return MageSkills.firebolt(c);
            case MANA_SHIELD: return MageSkills.manaShield(c);
            case LUMINESCENCE: return MageSkills.luminescence(c);
            case BACKSTAB: return RogueSkills.backstab(c);
            case LOCKPICKING: return RogueSkills.lockpicking(c);
            case SMOKE_BOMB: return RogueSkills.smokeBomb(c);
            case SHIELD_BASH: return WarriorSkills.shieldBash(c);
            case WAR_CRY: return WarriorSkills.warCry(c);
            case HEAVY_CLEAVE: return WarriorSkills.heavyCleave(c);
            case MINOR_HEAL: return AcolyteSkills.minorHeal(c);
            case PURIFY: return AcolyteSkills.purify(c);
            case BLESSING: return AcolyteSkills.blessing(c);
            case IAIJUTSU: return SamuraiSkills.iaijutsu(c);
            case PARRY: return SamuraiSkills.parry(c);
            case CRESCENT_MOON: return SamuraiSkills.crescentMoon(c);
            case FALLING_BLOSSOMS: return SamuraiSkills.fallingBlossoms(c);
            default: return false; // passives are never cast
        }
    }

    /** server stop / new world: forget everything that is only kept in memory */
    public static void clearAll() {
        Sched.clear();
        PState.clear();
        Smoke.clear();
        WarriorSkills.clear();
    }
}
