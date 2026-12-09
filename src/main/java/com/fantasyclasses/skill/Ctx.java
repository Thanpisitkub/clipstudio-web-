package com.fantasyclasses.skill;

import com.fantasyclasses.core.ClassType;
import com.fantasyclasses.core.Leveling;
import com.fantasyclasses.core.SkillType;
import com.fantasyclasses.core.StatMath;
import com.fantasyclasses.data.PlayerClassData;
import com.fantasyclasses.server.ClassManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Everything a skill needs about one cast. */
public final class Ctx {
    public final ServerPlayer p;
    public final ServerLevel level;
    public final PlayerClassData d;
    public final SkillType s;
    public final MinecraftServer server;
    public final long tick;

    Ctx(ServerPlayer p, PlayerClassData d, SkillType s) {
        this.p = p;
        this.level = p.serverLevel();
        this.d = d;
        this.s = s;
        this.server = p.getServer();
        this.tick = server.getTickCount();
    }

    public ClassType cls() { return d.classType(); }

    public int lv() { return d.level; }

    public double power() { return Leveling.powerMult(d.level); }

    public double physScale() { return Dmg.scale(d, Dmg.Kind.PHYSICAL); }

    public double magicScale() { return Dmg.scale(d, Dmg.Kind.MAGIC); }

    /** WIS based healing multiplier including the level power */
    public double healScale() {
        ClassType c = cls();
        double wis = c == null ? 5.0 : c.stat(StatMath.WIS, d.level);
        return StatMath.healMult(wis) * power();
    }

    public PState state() { return PState.of(p.getUUID()); }

    /** small Class EXP reward for a skill that did something useful */
    public void exp(double amount) { ClassManager.addExp(p, amount); }

    /** blocks the player from starting another skill for a while (wind-ups, dashes) */
    public void lock(int ticks) { state().castLockUntil = tick + ticks; }
}
