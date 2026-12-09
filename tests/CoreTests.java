import com.fantasyclasses.core.*;
import com.fantasyclasses.core.PartyManager.*;

import java.util.*;

/** Plain-Java tests of the pure logic (no Minecraft needed). Exit code 1 if anything fails. */
public class CoreTests {
    static int pass = 0, fail = 0;

    static void check(boolean cond, String name) {
        if (cond) { pass++; } else { fail++; System.out.println("FAIL: " + name); }
    }

    static void eq(Object a, Object b, String name) {
        boolean ok = Objects.equals(a, b);
        if (ok) pass++; else { fail++; System.out.println("FAIL: " + name + " expected=" + b + " actual=" + a); }
    }

    static UUID u(int n) { return new UUID(0L, n); }

    public static void main(String[] args) {
        partyBasics();
        partyInvites();
        partyManagement();
        partyOffline();
        partyPersistence();
        leveling();
        classData();
        statMath();
        lang();
        passiveMath();
        System.out.println("tests passed=" + pass + " failed=" + fail);
        if (fail > 0) System.exit(1);
    }

    // ------------------------------------------------------------------ party
    static PartyManager pm() { return new PartyManager(Config.defaults()); }

    static void partyBasics() {
        PartyManager m = pm();
        UUID a = u(1), b = u(2);
        CreateRes c = m.create(a, 0);
        eq(c.code, Result.OK, "create ok");
        check(m.isLeader(a), "creator is leader");
        eq(m.create(a, 0).code, Result.ALREADY_IN_PARTY, "cannot create twice");
        eq(m.partyOf(a).size(), 1, "party starts with 1");
        check(!m.isLeader(b), "non member not leader");
        eq(m.invite(b, a, 0).code, Result.NOT_IN_PARTY, "non member cannot invite");
    }

    static void partyInvites() {
        PartyManager m = pm();
        UUID a = u(1), b = u(2), c = u(3), d = u(4), e = u(5), f = u(6), g = u(7);
        m.create(a, 0);
        eq(m.invite(a, a, 0).code, Result.SELF_TARGET, "self invite blocked");
        InviteRes r = m.invite(a, b, 1000);
        eq(r.code, Result.OK, "invite ok");
        eq(r.invite.expiresAt, 61000L, "invite expires after 60s");
        eq(m.invite(a, b, 2000).code, Result.ALREADY_INVITED, "duplicate invite blocked");
        eq(m.invitesFor(b, 2000).size(), 1, "one pending invite");
        eq(m.accept(b, m.partyOf(a).id, 3000), Result.OK, "accept ok");
        check(m.sameParty(a, b), "now same party");
        eq(m.invitesFor(b, 3000).size(), 0, "invites cleared after accept");
        eq(m.invite(a, b, 3000).code, Result.TARGET_IN_PARTY, "cannot invite member");
        eq(m.accept(b, m.partyOf(a).id, 3000), Result.ALREADY_IN_PARTY, "cannot accept twice");

        // expiry
        InviteRes r2 = m.invite(a, c, 10_000);
        eq(m.accept(c, m.partyOf(a).id, 10_000 + 60_000), Result.INVITE_EXPIRED, "expired invite rejected");
        eq(m.invitesFor(c, 10_000).size(), 0, "expired invite removed");
        InviteRes r3 = m.invite(a, c, 80_000);
        eq(r3.code, Result.OK, "can re-invite after expiry");
        List<Invite> exp = m.expireInvites(80_000 + 60_000);
        eq(exp.size(), 1, "expireInvites returns expired");
        eq(m.accept(c, m.partyOf(a).id, 80_000), Result.NO_INVITE, "gone after expire sweep");

        // capacity (max 5)
        m.invite(a, c, 100_000); m.accept(c, m.partyOf(a).id, 100_001);
        m.invite(a, d, 100_002); m.accept(d, m.partyOf(a).id, 100_003);
        m.invite(a, e, 100_004); m.accept(e, m.partyOf(a).id, 100_005);
        eq(m.partyOf(a).size(), 5, "party reaches 5");
        eq(m.invite(a, f, 100_006).code, Result.PARTY_FULL, "party full blocks invite");

        // invite received while full is re-checked on accept
        PartyManager m2 = pm();
        m2.create(a, 0);
        for (int i = 2; i <= 4; i++) { m2.invite(a, u(i), 0); m2.accept(u(i), m2.partyOf(a).id, 1); }
        m2.invite(a, u(5), 2);          // 4 members + invite
        m2.invite(a, u(6), 3);          // a second pending invite
        eq(m2.accept(u(5), m2.partyOf(a).id, 4), Result.OK, "5th member joins");
        eq(m2.accept(u(6), m2.partyOf(a).id, 5), Result.PARTY_FULL, "6th rejected on accept");

        // decline
        PartyManager m3 = pm();
        m3.create(a, 0);
        m3.invite(a, b, 0);
        Invite dec = m3.decline(b, m3.partyOf(a).id);
        check(dec != null && dec.inviter.equals(a), "decline returns invite");
        eq(m3.accept(b, m3.partyOf(a).id, 1), Result.NO_INVITE, "declined invite cannot be accepted");
        check(m3.decline(b, m3.partyOf(a).id) == null, "decline twice returns null");

        // only the leader invites
        PartyManager m4 = pm();
        m4.create(a, 0);
        m4.invite(a, b, 0); m4.accept(b, m4.partyOf(a).id, 1);
        eq(m4.invite(b, c, 2).code, Result.NOT_LEADER, "member cannot invite");

        // invite from a party that disbanded
        PartyManager m5 = pm();
        m5.create(a, 0);
        m5.invite(a, b, 0);
        UUID pid = m5.partyOf(a).id;
        m5.disband(a);
        eq(m5.accept(b, pid, 1), Result.NO_INVITE, "invites removed on disband");

        // player in two invites from two parties: accepting one clears the other
        PartyManager m6 = pm();
        m6.create(a, 0); m6.create(c, 0);
        m6.invite(a, b, 0); m6.invite(c, b, 0);
        eq(m6.invitesFor(b, 1).size(), 2, "two pending invites");
        eq(m6.accept(b, m6.partyOf(a).id, 1), Result.OK, "accept first");
        eq(m6.invitesFor(b, 1).size(), 0, "other invites cleared");
        eq(m6.accept(b, m6.partyOf(c).id, 1), Result.ALREADY_IN_PARTY, "one party per player");
    }

    static void partyManagement() {
        UUID a = u(1), b = u(2), c = u(3), x = u(9);
        PartyManager m = pm();
        m.create(a, 0);
        m.invite(a, b, 0); m.accept(b, m.partyOf(a).id, 1);
        m.invite(a, c, 0); m.accept(c, m.partyOf(a).id, 1);
        eq(m.kick(b, c), Result.NOT_LEADER, "member cannot kick");
        eq(m.kick(a, a), Result.SELF_TARGET, "cannot kick self");
        eq(m.kick(a, x), Result.NOT_A_MEMBER, "cannot kick stranger");
        eq(m.kick(x, a), Result.NOT_IN_PARTY, "stranger cannot kick");
        eq(m.kick(a, c), Result.OK, "kick ok");
        check(m.partyOf(c) == null, "kicked member has no party");
        eq(m.transferLeader(b, a, null), Result.NOT_LEADER, "member cannot transfer");
        eq(m.transferLeader(a, a, null), Result.SELF_TARGET, "cannot transfer to self");
        eq(m.transferLeader(a, c, null), Result.NOT_A_MEMBER, "cannot transfer to non member");
        eq(m.transferLeader(a, b, uu -> false), Result.TARGET_OFFLINE, "cannot transfer to offline");
        eq(m.transferLeader(a, b, uu -> true), Result.OK, "transfer ok");
        check(m.isLeader(b) && !m.isLeader(a), "leader changed");
        eq(m.disband(a).code, Result.NOT_LEADER, "old leader cannot disband");

        // leader leaves -> next member becomes leader
        LeaveRes lr = m.leave(b, uu -> true);
        check(lr.code == Result.OK && !lr.disbanded && a.equals(lr.newLeader), "leader leave transfers");
        check(m.isLeader(a), "a is leader again");
        LeaveRes lr2 = m.leave(a, uu -> true);
        check(lr2.disbanded, "last member leaving removes the party");
        eq(m.partyCount(), 0, "no parties left");
        eq(m.leave(a, null).code, Result.NOT_IN_PARTY, "leave without party");

        // member leaves
        PartyManager m2 = pm();
        m2.create(a, 0); m2.invite(a, b, 0); m2.accept(b, m2.partyOf(a).id, 1);
        LeaveRes lr3 = m2.leave(b, null);
        check(lr3.code == Result.OK && lr3.newLeader == null && lr3.remaining.size() == 1, "member leaves");

        // disband
        PartyManager m3 = pm();
        m3.create(a, 0); m3.invite(a, b, 0); m3.accept(b, m3.partyOf(a).id, 1);
        DisbandRes d = m3.disband(a);
        check(d.code == Result.OK && d.formerMembers.size() == 2, "disband returns members");
        check(m3.partyOf(a) == null && m3.partyOf(b) == null, "nobody in a party after disband");
        eq(m3.create(b, 0).code, Result.OK, "members can create after disband");
    }

    static void partyOffline() {
        UUID a = u(1), b = u(2), c = u(3);
        Set<UUID> online = new HashSet<>(Arrays.asList(a, b, c));
        PartyManager m = new PartyManager(new Config(5, 60_000, 1000, 5000));
        m.create(a, 0);
        m.invite(a, b, 0); m.accept(b, m.partyOf(a).id, 1);
        m.invite(a, c, 0); m.accept(c, m.partyOf(a).id, 1);
        online.remove(a); m.markOffline(a, 10_000);
        check(m.tickOffline(10_500, online::contains).isEmpty(), "leader not replaced before the delay");
        List<Event> ev = m.tickOffline(11_001, online::contains);
        eq(ev.size(), 1, "leader auto transfer event");
        eq(ev.get(0).type, EventType.LEADER_AUTO_TRANSFER, "event type");
        check(m.isLeader(b), "next online member leads");
        // the old leader stays in the party (rejoin support)
        check(m.partyOf(a) != null, "offline member stays in party");
        m.markOnline(a); online.add(a);
        check(m.tickOffline(12_000, online::contains).isEmpty(), "nothing happens when everybody is online");
        // member expiry
        online.remove(c); m.markOffline(c, 20_000);
        check(m.tickOffline(24_999, online::contains).isEmpty(), "member kept before expiry");
        List<Event> ev2 = m.tickOffline(25_000, online::contains);
        check(ev2.size() == 1 && ev2.get(0).type == EventType.MEMBER_EXPIRED, "member expired");
        check(m.partyOf(c) == null, "expired member removed");
        // leader alone and offline too long -> party removed
        online.remove(a); online.remove(b);
        m.markOffline(a, 30_000); m.markOffline(b, 30_000);
        List<Event> ev3 = m.tickOffline(40_000, online::contains);
        check(m.partyCount() == 0, "party with only expired members is removed");
        check(ev3.stream().anyMatch(e -> e.type == EventType.PARTY_REMOVED), "party removed event");
    }

    static void partyPersistence() {
        UUID a = u(1), b = u(2), c = u(3);
        PartyManager m = pm();
        m.create(a, 5);
        m.invite(a, b, 5); m.accept(b, m.partyOf(a).id, 6);
        Party p = m.partyOf(a);
        PartyManager m2 = pm();
        Party q = m2.restore(p.id, p.leader(), new ArrayList<>(p.members()), p.createdAt);
        check(q != null && m2.isLeader(a) && m2.sameParty(a, b), "restore keeps leader and members");
        eq(m2.restore(UUID.randomUUID(), c, Arrays.asList(a, c), 0).members().size(), 1, "restore drops members already in a party");
        eq(m2.restore(UUID.randomUUID(), c, new ArrayList<UUID>(), 0), null, "restore of empty party ignored");
        m2.markOffline(b, 77);
        check(m2.offlineSnapshot().containsKey(b), "offline snapshot");
    }

    // ------------------------------------------------------------------ levels
    static void leveling() {
        eq(Leveling.expToNext(1), 40L, "exp 1->2");
        eq(Leveling.expToNext(Leveling.MAX_LEVEL), 0L, "no exp at max level");
        check(Leveling.expToNext(10) > Leveling.expToNext(9), "exp grows");
        Leveling.Gain g = Leveling.addExp(1, 0, 40);
        check(g.level == 2 && g.exp == 0 && g.levelsGained == 1, "exact level up");
        Leveling.Gain g2 = Leveling.addExp(1, 0, 1_000_000);
        check(g2.level == Leveling.MAX_LEVEL && g2.exp == 0, "caps at max level");
        Leveling.Gain g3 = Leveling.addExp(5, 3, 0);
        check(g3.level == 5 && g3.exp == 3 && g3.levelsGained == 0, "zero exp changes nothing");
        Leveling.Gain g4 = Leveling.addExp(1, 39, 1);
        check(g4.level == 2, "carry over");
        eq(Leveling.tier(1), 1, "tier 1"); eq(Leveling.tier(7), 2, "tier 2"); eq(Leveling.tier(30), 5, "tier 5");
        check(Math.abs(Leveling.powerMult(30) - 1.4) < 1e-9, "power at max");
        check(Math.abs(Leveling.cooldownMult(30) - 0.84) < 1e-9, "cooldown at max");
        long total = Leveling.totalExpFor(30);
        check(total > 10000 && total < 40000, "total exp to max is sane: " + total);
    }

    static void classData() {
        eq(ClassType.values().length, 6, "six classes");
        int totalSkills = 0;
        for (ClassType c : ClassType.values()) {
            check(c.actives().size() >= 3 && c.actives().size() <= 6, c.id + " has 3-6 actives");
            check(c.passives().size() >= 1, c.id + " has a passive");
            check(c.baseStats.length == 6 && c.growth.length == 6, c.id + " stats");
            totalSkills += c.actives().size() + c.passives().size();
            for (int i = 0; i < c.actives().size(); i++) eq(c.actives().get(i).order, i, c.id + " active order " + i);
            check(ClassType.byId(c.id) == c, c.id + " byId");
            for (SkillType s : c.actives()) {
                check(s.unlock >= 1 && s.unlock <= Leveling.MAX_LEVEL, s.id + " unlock level");
                check(s.cooldownSec > 0, s.id + " has a cooldown");
            }
            for (SkillType s : c.passives()) check(s.unlock == 1, s.id + " passive always on");
        }
        eq(totalSkills, 27, "27 skills in total");
        eq(ClassType.SAMURAI.actives().size(), 4, "samurai has 4 actives");
        eq(ClassType.SAMURAI.passives().size(), 3, "samurai has 3 passives");
        eq(SkillType.byId("firebolt"), SkillType.FIREBOLT, "skill byId");
        check(SkillType.byId("nope") == null, "unknown skill");
        Set<String> ids = new HashSet<>();
        for (SkillType s : SkillType.values()) check(ids.add(s.id), "unique skill id " + s.id);
        check(ClassType.MAGE.hpBase < 0, "mage has low HP");
        check(ClassType.WARRIOR.hpBase > 0, "warrior has high HP");
        check(ClassType.MAGE.baseStats[StatMath.INT] >= 9 && ClassType.MAGE.baseStats[StatMath.WIS] >= 9, "mage INT/WIS high");
        check(ClassType.ROGUE.baseStats[StatMath.AGI] >= 9 && ClassType.ROGUE.baseStats[StatMath.DEX] >= 9, "rogue AGI/DEX high");
        check(ClassType.WARRIOR.baseStats[StatMath.STR] >= 9 && ClassType.WARRIOR.baseStats[StatMath.VIT] >= 9, "warrior STR/VIT high");
        check(ClassType.ACOLYTE.baseStats[StatMath.WIS] >= 9, "acolyte WIS high");
        check(ClassType.SAMURAI.baseStats[StatMath.AGI] >= 9 && ClassType.SAMURAI.baseStats[StatMath.DEX] >= 9, "samurai AGI/DEX high");
        for (int i = 0; i < 6; i++) eq(ClassType.NOVICE.baseStats[i], 5.0, "novice balanced stat " + i);
    }

    static void statMath() {
        check(Math.abs(StatMath.meleeMult(5) - 1.0) < 1e-9, "neutral stat = x1");
        check(StatMath.meleeMult(10) > StatMath.meleeMult(5), "STR helps");
        check(StatMath.critChance(1000) <= 0.5, "crit capped");
        check(StatMath.dodgeChance(1000) <= 0.30, "dodge capped");
        check(StatMath.dodgeChance(0) == 0.0, "no negative dodge");
        for (ClassType c : ClassType.values()) {
            for (int lv : new int[]{1, 15, 30}) {
                double hp = StatMath.maxHealthDelta(c, lv, c.stat(StatMath.VIT, lv));
                check(hp >= -8 && hp <= 24, c.id + " hp delta sane at " + lv);
            }
        }
        check(StatMath.maxHealthDelta(ClassType.MAGE, 1, ClassType.MAGE.stat(2, 1)) <= -5.0, "mage L1 is fragile");
    }

    // ------------------------------------------------------------------ language
    static void lang() {
        // These need the resource files on the classpath (the test script adds src/main/resources)
        check(Lang.has("th", "ui.ok") || Lang.keys("th").isEmpty() == false, "thai table loads");
        Set<String> th = new TreeSet<>(Lang.keys("th")), en = new TreeSet<>(Lang.keys("en"));
        Set<String> onlyTh = new TreeSet<>(th); onlyTh.removeAll(en);
        Set<String> onlyEn = new TreeSet<>(en); onlyEn.removeAll(th);
        check(onlyTh.isEmpty(), "keys missing in en: " + onlyTh);
        check(onlyEn.isEmpty(), "keys missing in th: " + onlyEn);
        for (ClassType c : ClassType.values()) {
            for (String suffix : new String[]{"name", "title", "desc", "focus"}) {
                String k = "class." + c.id + "." + suffix;
                check(Lang.has("th", k) && Lang.has("en", k), "lang key " + k);
            }
        }
        for (SkillType s : SkillType.values()) {
            check(Lang.has("th", s.nameKey()) && Lang.has("en", s.nameKey()), "lang key " + s.nameKey());
            check(Lang.has("th", s.descKey()) && Lang.has("en", s.descKey()), "lang key " + s.descKey());
        }
        for (String st : ClassType.STAT_IDS) check(Lang.has("th", "stat." + st) && Lang.has("en", "stat." + st), "stat key " + st);
        // formatting
        Lang.setCurrent("en");
        check(Lang.parseFlat("{\"a\":\"x\\u0e01y\"}").get("a").equals("xกy"), "json unicode escape");
        for (String l : Lang.LANGS) {
            for (String k : Lang.keys(l)) {
                String v = Lang.tr(l, k);
                // every placeholder {n} that appears must be formatted away when args are given
                check(v != null && !v.isEmpty(), "non empty text " + l + ":" + k);
            }
        }
        check(Lang.tr("en", "no.such.key").equals("no.such.key"), "missing key returns the key");
        Lang.setCurrent("th");
    }

    // ------------------------------------------------------------------ passives and kill EXP
    static void passiveMath() {
        double start = Tuning.FIGHTING_SPIRIT_START;
        eq(StatMath.fightingSpirit(1.0), 0.0, "fighting spirit is off at full health");
        eq(StatMath.fightingSpirit(start), 0.0, "fighting spirit starts at the threshold");
        eq(StatMath.fightingSpirit(0.10), 1.0, "fighting spirit is full at 10% health");
        eq(StatMath.fightingSpirit(0.0), 1.0, "fighting spirit is clamped at 0% health");
        double prev = -1.0;
        for (int i = 100; i >= 0; i--) {
            double v = StatMath.fightingSpirit(i / 100.0);
            check(v >= prev - 1e-12 && v >= 0.0 && v <= 1.0, "fighting spirit grows as health drops (" + i + "%)");
            prev = v;
        }
        eq(StatMath.bushidoBonus(20, 20, false), 0.0, "bushido: no bonus against an equal enemy");
        eq(StatMath.bushidoBonus(30, 20, false), Tuning.BUSHIDO_DMG, "bushido: bonus against 1.5x health");
        eq(StatMath.bushidoBonus(29.9, 20, false), 0.0, "bushido: just below the ratio gives nothing");
        eq(StatMath.bushidoBonus(10, 20, true), Tuning.BUSHIDO_BOSS_DMG, "bushido: boss bonus");
        eq(StatMath.bushidoBonus(100, 0, false), 0.0, "bushido: zero own health is safe");

        eq(StatMath.threatLevel(4, 0, 20), 0, "inspect: a chicken is harmless");
        check(StatMath.threatLevel(20, 3, 20) >= 1, "inspect: a zombie is a threat");
        eq(StatMath.threatLevel(300, 12, 20), 4, "inspect: a boss is deadly");
        int last = -1;
        for (double hp = 1; hp <= 400; hp += 7) {
            int t = StatMath.threatLevel(hp, 6, 20);
            check(t >= last && t >= 0 && t <= 4, "inspect: threat does not drop when health grows (" + hp + ")");
            last = t;
        }
        check(StatMath.threatLevel(40, 3, 60) <= StatMath.threatLevel(40, 3, 20), "inspect: a sturdier viewer sees less danger");

        check(Leveling.killExp(20, true, false) > Leveling.killExp(20, false, false), "kill exp: hostile gives more than passive");
        check(Leveling.killExp(200, true, true) > Leveling.killExp(200, true, false), "kill exp: bosses give more");
        check(Leveling.killExp(0, false, false) >= 1, "kill exp: at least 1");
        check(Leveling.killExp(-5, true, false) >= 1, "kill exp: negative health is safe");
        long lastExp = 0;
        for (double hp = 1; hp <= 1000; hp *= 1.7) {
            long e = Leveling.killExp(hp, true, false);
            check(e >= lastExp, "kill exp grows with health (" + hp + ")");
            lastExp = e;
        }
        // a first level needs a sensible number of kills (not a handful, not hundreds)
        long zombie = Leveling.killExp(20, true, false);
        long kills = (Leveling.expToNext(1) + zombie - 1) / zombie;
        check(kills >= 3 && kills <= 40, "level 2 needs a sensible number of zombie kills: " + kills);
    }
}
