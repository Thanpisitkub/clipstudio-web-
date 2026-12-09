package com.fantasyclasses.party;

import com.fantasyclasses.FantasyClasses;
import com.fantasyclasses.config.FcConfig;
import com.fantasyclasses.core.PartyManager;
import com.fantasyclasses.core.PartyManager.Invite;
import com.fantasyclasses.core.PartyManager.Party;
import com.fantasyclasses.core.PartyManager.Result;
import com.fantasyclasses.data.PartySavedData;
import com.fantasyclasses.data.PlayerClassData;
import com.fantasyclasses.net.Net;
import com.fantasyclasses.net.Packets;
import com.fantasyclasses.server.ClassManager;
import com.fantasyclasses.server.Msg;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The server side of the party system: glue between {@link PartyManager} (the rules), the network packets, the
 * commands, the chat and the world save. Every request from a client or a command ends up in {@link #handle}, where
 * the rules are checked again - nobody can do anything to a party they are not allowed to.
 */
public final class PartyService {
    private static final int STATE_PERIOD_TICKS = 20;
    private static final int ACTIONS_PER_SECOND = 12;
    private static final int MAX_CHAT = 256;
    private static final int MAX_ONLINE_LIST = 200;

    private static PartyManager mgr = new PartyManager(PartyManager.Config.defaults());
    private static MinecraftServer server;
    private static PartySavedData data;

    /** last known names (parties show offline members too) */
    private static final Map<UUID, String> NAMES = new HashMap<>();
    /** players whose normal chat goes to the party */
    private static final Set<UUID> CHAT_ON = new HashSet<>();
    /** players that are being logged out right now (still in the player list during the event) */
    private static final Set<UUID> LEAVING = new HashSet<>();
    private static final Map<UUID, long[]> RATE = new HashMap<>();
    private static final Map<UUID, Long> LAST_ONLINE_REQUEST = new HashMap<>();

    private PartyService() {}

    // ------------------------------------------------------------------ lifecycle

    public static void onServerStarting(MinecraftServer s) {
        server = s;
        PartyManager.Config cfg;
        try {
            FcConfig.Server c = FcConfig.SERVER;
            cfg = new PartyManager.Config(c.partyMaxSize.get(), c.partyInviteSeconds.get() * 1000L,
                    c.leaderOfflineTransferSeconds.get() * 1000L, c.memberOfflineExpireHours.get() * 3600_000L);
        } catch (RuntimeException e) {
            FantasyClasses.LOGGER.warn("Party config not ready, using defaults: {}", e.toString());
            cfg = PartyManager.Config.defaults();
        }
        mgr = new PartyManager(cfg);
        NAMES.clear();
        CHAT_ON.clear();
        LEAVING.clear();
        RATE.clear();
        LAST_ONLINE_REQUEST.clear();
        data = PartySavedData.get(s);
        PartySavedData.Snapshot snap = data.loaded();
        for (PartySavedData.SavedParty sp : snap.parties) mgr.restore(sp.id, sp.leader, sp.members, sp.createdAt);
        NAMES.putAll(snap.names);
        long now = nowMs();
        for (Party p : mgr.allParties()) {
            for (UUID m : p.members()) {
                Long since = snap.offlineSince.get(m);
                mgr.restoreOffline(m, since != null ? since : now);
            }
        }
        data.setSource(PartyService::snapshot);
        FantasyClasses.LOGGER.info("Parties loaded: {}", mgr.partyCount());
    }

    public static void onServerStopped() {
        if (data != null) data.setSource(null);
        data = null;
        server = null;
        mgr = new PartyManager(PartyManager.Config.defaults());
        NAMES.clear();
        CHAT_ON.clear();
        LEAVING.clear();
        RATE.clear();
        LAST_ONLINE_REQUEST.clear();
    }

    private static PartySavedData.Snapshot snapshot() {
        PartySavedData.Snapshot s = new PartySavedData.Snapshot();
        for (Party p : mgr.allParties()) {
            s.parties.add(new PartySavedData.SavedParty(p.id, p.leader(), p.createdAt, new ArrayList<>(p.members())));
            for (UUID m : p.members()) {
                String n = NAMES.get(m);
                if (n != null) s.names.put(m, n);
            }
        }
        s.offlineSince.putAll(mgr.offlineSnapshot());
        return s;
    }

    private static void dirty() {
        if (data != null) data.setDirty();
    }

    // ------------------------------------------------------------------ queries used by the rest of the mod

    public static boolean sameParty(UUID a, UUID b) { return mgr.sameParty(a, b); }

    public static boolean inParty(UUID id) { return mgr.partyOf(id) != null; }

    /** online members of the player's party, including the player; just the player when there is no party */
    public static List<ServerPlayer> onlineMembers(ServerPlayer p) {
        List<ServerPlayer> out = new ArrayList<>();
        Party party = mgr.partyOf(p.getUUID());
        if (party != null && server != null) {
            for (UUID m : party.members()) {
                if (m.equals(p.getUUID())) continue;
                ServerPlayer sp = onlinePlayer(m);
                if (sp != null) out.add(sp);
            }
        }
        out.add(0, p);
        return out;
    }

    static long nowMs() { return System.currentTimeMillis(); }

    private static ServerPlayer onlinePlayer(UUID id) {
        if (server == null || LEAVING.contains(id)) return null;
        return server.getPlayerList().getPlayer(id);
    }

    private static boolean isOnline(UUID id) { return onlinePlayer(id) != null; }

    static String nameOf(UUID id) {
        ServerPlayer p = onlinePlayer(id);
        if (p != null) {
            String n = p.getGameProfile().getName();
            NAMES.put(id, n);
            return n;
        }
        String n = NAMES.get(id);
        if (n != null) return n;
        if (server != null) {
            PlayerClassData d = ClassManager.find(server, id);
            if (d != null && d.name != null && !d.name.isEmpty()) return d.name;
        }
        return "?";
    }

    // ------------------------------------------------------------------ player lifecycle

    public static void onLogin(ServerPlayer p) {
        if (server == null) return;
        UUID id = p.getUUID();
        String name = p.getGameProfile().getName();
        NAMES.put(id, name);
        Party party = mgr.partyOf(id);
        if (party == null) {
            sendState(p);
            return;
        }
        mgr.markOnline(id);
        dirty();
        for (UUID m : party.members()) {
            ServerPlayer o = onlinePlayer(m);
            if (o != null && o != p) Msg.chat(o, "party.msg.member_online", name);
        }
        Msg.chat(p, "party.msg.rejoined");
        pushState(party);
    }

    public static void onLogout(ServerPlayer p) {
        if (server == null) return;
        UUID id = p.getUUID();
        CHAT_ON.remove(id);
        RATE.remove(id);
        LAST_ONLINE_REQUEST.remove(id);
        Party party = mgr.partyOf(id);
        if (party == null) return;
        LEAVING.add(id);
        try {
            mgr.markOffline(id, nowMs());
            dirty();
            String name = p.getGameProfile().getName();
            for (UUID m : party.members()) {
                ServerPlayer o = onlinePlayer(m);
                if (o != null) Msg.chat(o, "party.msg.member_offline", name);
            }
            pushState(party);
        } finally {
            LEAVING.remove(id);
        }
    }

    // ------------------------------------------------------------------ periodic work

    public static void tick(MinecraftServer s) {
        if (server == null) return;
        if (s.getTickCount() % STATE_PERIOD_TICKS != 0) return;
        long now = nowMs();

        for (Invite inv : mgr.expireInvites(now)) {
            ServerPlayer inviter = onlinePlayer(inv.inviter);
            ServerPlayer target = onlinePlayer(inv.target);
            if (inviter != null) Msg.chat(inviter, "party.msg.invite_expired_sent", nameOf(inv.target));
            if (target != null) {
                Msg.chat(target, "party.msg.invite_expired", nameOf(inv.inviter));
                Net.toPlayer(target, new Packets.PartyInvite(new Packets.InviteInfo(inv.partyId, "", 0, 0, 0), true));
            }
        }

        List<PartyManager.Event> events = mgr.tickOffline(now, PartyService::isOnline);
        for (PartyManager.Event ev : events) {
            Party party = mgr.party(ev.partyId);
            if (party == null) continue;
            if (ev.type == PartyManager.EventType.LEADER_AUTO_TRANSFER) {
                toMembers(party, "party.msg.leader_auto", nameOf(ev.player), nameOf(ev.other));
            } else if (ev.type == PartyManager.EventType.MEMBER_EXPIRED) {
                toMembers(party, "party.msg.member_expired", nameOf(ev.player));
            }
        }
        if (!events.isEmpty()) dirty();

        // keep the health bars and the invite timers of the interface in sync
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            UUID id = p.getUUID();
            if (mgr.partyOf(id) != null || !mgr.invitesFor(id, now).isEmpty()) sendState(p);
        }
    }

    // ------------------------------------------------------------------ requests

    private static boolean allow(ServerPlayer p) {
        long t = server.getTickCount();
        long[] w = RATE.computeIfAbsent(p.getUUID(), k -> new long[]{t, 0});
        if (t - w[0] >= 20) {
            w[0] = t;
            w[1] = 0;
        }
        return ++w[1] <= ACTIONS_PER_SECOND;
    }

    /** Entry point of every party request (packet or command). {@code target} is a player id, or a party id for accept / decline. */
    public static void handle(ServerPlayer p, int action, UUID target, String text) {
        if (server == null || p == null) return;
        if (!allow(p)) return;
        UUID id = p.getUUID();
        NAMES.put(id, p.getGameProfile().getName());
        switch (action) {
            case Packets.PartyAction.CREATE -> create(p);
            case Packets.PartyAction.INVITE -> invite(p, target);
            case Packets.PartyAction.ACCEPT -> accept(p, target);
            case Packets.PartyAction.DECLINE -> decline(p, target);
            case Packets.PartyAction.KICK -> kick(p, target);
            case Packets.PartyAction.TRANSFER -> transfer(p, target);
            case Packets.PartyAction.LEAVE -> leave(p);
            case Packets.PartyAction.DISBAND -> disband(p);
            case Packets.PartyAction.REQUEST_ONLINE -> sendOnline(p);
            case Packets.PartyAction.CHAT_TOGGLE -> toggleChat(p);
            case Packets.PartyAction.CHAT -> sendChat(p, text);
            default -> { /* unknown action from a modified client: ignore */ }
        }
    }

    private static void create(ServerPlayer p) {
        PartyManager.CreateRes r = mgr.create(p.getUUID(), nowMs());
        if (r.code != Result.OK) {
            error(p, r.code);
            sendState(p);
            return;
        }
        dirty();
        Msg.chat(p, "party.msg.created");
        sendState(p);
    }

    private static void invite(ServerPlayer p, UUID target) {
        if (target == null) return;
        ServerPlayer tp = onlinePlayer(target);
        if (tp == null) {
            Msg.chat(p, "party.err.target_offline");
            return;
        }
        long now = nowMs();
        PartyManager.InviteRes r = mgr.invite(p.getUUID(), target, now);
        if (r.code != Result.OK) {
            error(p, r.code, tp.getGameProfile().getName());
            return;
        }
        Party party = mgr.partyOf(p.getUUID());
        String tn = tp.getGameProfile().getName();
        Msg.chat(p, "party.msg.invite_sent", tn);
        Msg.chat(tp, "party.msg.invite_received", p.getGameProfile().getName());
        Net.toPlayer(tp, new Packets.PartyInvite(inviteInfo(r.invite, party, now), false));
        sendState(tp);
        sendState(p);
    }

    private static void accept(ServerPlayer p, UUID partyId) {
        Result r = mgr.accept(p.getUUID(), partyId, nowMs());
        closeInvite(p, partyId);
        if (r != Result.OK) {
            error(p, r);
            sendState(p);
            return;
        }
        dirty();
        Party party = mgr.partyOf(p.getUUID());
        if (party == null) return;
        toMembers(party, "party.msg.joined", p.getGameProfile().getName());
        pushState(party);
    }

    private static void decline(ServerPlayer p, UUID partyId) {
        Invite inv = mgr.decline(p.getUUID(), partyId);
        closeInvite(p, partyId);
        if (inv != null) {
            ServerPlayer inviter = onlinePlayer(inv.inviter);
            if (inviter != null) {
                Msg.chat(inviter, "party.msg.declined", p.getGameProfile().getName());
                sendState(inviter);
            }
            Msg.chat(p, "party.msg.you_declined");
        } else {
            Msg.chat(p, "party.err.no_invite");
        }
        sendState(p);
    }

    private static void kick(ServerPlayer p, UUID target) {
        if (target == null) return;
        Party party = mgr.partyOf(p.getUUID());
        String kname = nameOf(target);
        Result r = mgr.kick(p.getUUID(), target);
        if (r != Result.OK) {
            error(p, r, kname);
            return;
        }
        dirty();
        CHAT_ON.remove(target);
        ServerPlayer kp = onlinePlayer(target);
        if (kp != null) {
            Msg.chat(kp, "party.msg.you_kicked");
            sendState(kp);
        }
        if (party != null) {
            toMembers(party, "party.msg.member_kicked", kname);
            pushState(party);
        }
    }

    private static void transfer(ServerPlayer p, UUID target) {
        if (target == null) return;
        Result r = mgr.transferLeader(p.getUUID(), target, PartyService::isOnline);
        if (r != Result.OK) {
            error(p, r, nameOf(target));
            return;
        }
        dirty();
        Party party = mgr.partyOf(p.getUUID());
        if (party == null) return;
        toMembers(party, "party.msg.leader_changed", nameOf(target));
        pushState(party);
    }

    private static void leave(ServerPlayer p) {
        UUID id = p.getUUID();
        Party party = mgr.partyOf(id);
        PartyManager.LeaveRes r = mgr.leave(id, PartyService::isOnline);
        if (r.code != Result.OK) {
            error(p, r.code);
            sendState(p);
            return;
        }
        dirty();
        CHAT_ON.remove(id);
        Msg.chat(p, "party.msg.you_left");
        sendState(p);
        if (party != null && !r.disbanded) {
            toMembers(party, "party.msg.member_left", p.getGameProfile().getName());
            if (r.newLeader != null) toMembers(party, "party.msg.leader_changed", nameOf(r.newLeader));
            pushState(party);
        }
    }

    private static void disband(ServerPlayer p) {
        PartyManager.DisbandRes r = mgr.disband(p.getUUID());
        if (r.code != Result.OK) {
            error(p, r.code);
            return;
        }
        dirty();
        for (UUID m : r.formerMembers) {
            CHAT_ON.remove(m);
            ServerPlayer sp = onlinePlayer(m);
            if (sp != null) {
                Msg.chat(sp, "party.msg.disbanded");
                sendState(sp);
            }
        }
    }

    private static void toggleChat(ServerPlayer p) {
        UUID id = p.getUUID();
        if (mgr.partyOf(id) == null) {
            Msg.chat(p, "party.err.not_in_party");
            return;
        }
        boolean on = CHAT_ON.add(id);
        if (!on) CHAT_ON.remove(id);
        Msg.chat(p, on ? "party.msg.chat_on" : "party.msg.chat_off");
        sendState(p);
    }

    // ------------------------------------------------------------------ chat

    /** the player's normal chat message while party chat is on; returns true when the message was taken over */
    public static boolean onChat(ServerPlayer p, String raw) {
        UUID id = p.getUUID();
        if (!CHAT_ON.contains(id)) return false;
        if (mgr.partyOf(id) == null) {
            CHAT_ON.remove(id);
            return false;
        }
        sendChat(p, raw);
        return true;
    }

    /** sends a message to the party of the player only (nobody else receives the packet) */
    public static boolean sendChat(ServerPlayer p, String raw) {
        if (server == null) return false;
        Party party = mgr.partyOf(p.getUUID());
        if (party == null) {
            Msg.chat(p, "party.err.not_in_party");
            return false;
        }
        String text = sanitize(raw);
        if (text.isEmpty()) return false;
        String name = p.getGameProfile().getName();
        Packets.PartyChat pk = new Packets.PartyChat(name, text);
        for (UUID m : party.members()) {
            ServerPlayer sp = onlinePlayer(m);
            if (sp != null) Net.toPlayer(sp, pk);
        }
        FantasyClasses.LOGGER.info("[Party {}] <{}> {}", party.id.toString().substring(0, 8), name, text);
        return true;
    }

    static String sanitize(String raw) {
        if (raw == null) return "";
        StringBuilder sb = new StringBuilder(Math.min(raw.length(), MAX_CHAT));
        for (int i = 0; i < raw.length() && sb.length() < MAX_CHAT; i++) {
            char c = raw.charAt(i);
            if (c < 0x20 || c == 0x7F || c == '§') continue; // control characters and formatting codes
            sb.append(c);
        }
        return sb.toString().trim();
    }

    // ------------------------------------------------------------------ messages / state

    private static void toMembers(Party party, String key, Object... args) {
        for (UUID m : party.members()) {
            ServerPlayer sp = onlinePlayer(m);
            if (sp != null) Msg.chat(sp, key, args);
        }
    }

    private static void error(ServerPlayer p, Result r, Object... args) {
        String key = switch (r) {
            case ALREADY_IN_PARTY -> "party.err.already_in_party";
            case NOT_IN_PARTY -> "party.err.not_in_party";
            case NOT_LEADER -> "party.err.not_leader";
            case PARTY_FULL -> "party.err.full";
            case SELF_TARGET -> "party.err.self";
            case TARGET_IN_PARTY -> "party.err.target_in_party";
            case ALREADY_INVITED -> "party.err.already_invited";
            case NO_INVITE -> "party.err.no_invite";
            case INVITE_EXPIRED -> "party.err.invite_expired";
            case NOT_A_MEMBER -> "party.err.not_member";
            case TARGET_OFFLINE -> "party.err.target_offline";
            case PARTY_NOT_FOUND -> "party.err.party_gone";
            default -> "party.err.generic";
        };
        Msg.chat(p, key, args);
    }

    private static void closeInvite(ServerPlayer p, UUID partyId) {
        Net.toPlayer(p, new Packets.PartyInvite(new Packets.InviteInfo(partyId, "", 0, 0, 0), true));
    }

    private static int secondsLeft(Invite i, long now) { return (int) Math.max(0L, (i.expiresAt - now + 999L) / 1000L); }

    private static Packets.InviteInfo inviteInfo(Invite i, Party party, long now) {
        return new Packets.InviteInfo(i.partyId, nameOf(i.inviter), party == null ? 0 : party.size(), mgr.config().maxSize, secondsLeft(i, now));
    }

    private static Packets.MemberInfo memberInfo(UUID m) {
        ServerPlayer sp = onlinePlayer(m);
        PlayerClassData d = server == null ? null : ClassManager.find(server, m);
        boolean has = d != null && d.hasClass();
        String cid = has ? d.classId : "";
        int lv = has ? d.level : 0;
        if (sp != null) {
            return new Packets.MemberInfo(m, sp.getGameProfile().getName(), true, cid, lv, sp.getHealth(), sp.getMaxHealth());
        }
        return new Packets.MemberInfo(m, nameOf(m), false, cid, lv, 0.0F, 0.0F);
    }

    static Packets.PartyState buildState(ServerPlayer viewer, long now) {
        UUID id = viewer.getUUID();
        Party party = mgr.partyOf(id);
        List<Packets.MemberInfo> members = new ArrayList<>();
        List<Packets.SentInvite> sent = new ArrayList<>();
        if (party != null) {
            members.add(memberInfo(party.leader()));
            for (UUID m : party.members()) if (!m.equals(party.leader())) members.add(memberInfo(m));
            if (party.leader().equals(id)) {
                for (Invite i : mgr.invitesFromParty(party.id, now)) sent.add(new Packets.SentInvite(i.target, nameOf(i.target), secondsLeft(i, now)));
            }
        }
        List<Packets.InviteInfo> invites = new ArrayList<>();
        for (Invite i : mgr.invitesFor(id, now)) invites.add(inviteInfo(i, mgr.party(i.partyId), now));
        return new Packets.PartyState(party != null, party == null ? null : party.id, party == null ? null : party.leader(),
                CHAT_ON.contains(id), mgr.config().maxSize, members, invites, sent);
    }

    public static void sendState(ServerPlayer p) {
        if (server == null || p == null) return;
        Net.toPlayer(p, buildState(p, nowMs()));
    }

    private static void pushState(Party party) {
        for (UUID m : party.members()) {
            ServerPlayer sp = onlinePlayer(m);
            if (sp != null) sendState(sp);
        }
    }

    private static void sendOnline(ServerPlayer p) {
        long t = server.getTickCount();
        Long last = LAST_ONLINE_REQUEST.get(p.getUUID());
        if (last != null && t - last < 10) return;
        LAST_ONLINE_REQUEST.put(p.getUUID(), t);
        long now = nowMs();
        Party mine = mgr.partyOf(p.getUUID());
        Set<UUID> invited = new HashSet<>();
        if (mine != null) for (Invite i : mgr.invitesFromParty(mine.id, now)) invited.add(i.target);
        List<Packets.OnlineEntry> list = new ArrayList<>();
        for (ServerPlayer o : server.getPlayerList().getPlayers()) {
            if (o == p) continue;
            int flags = 0;
            if (mgr.partyOf(o.getUUID()) != null) flags |= Packets.OnlineEntry.IN_PARTY;
            if (invited.contains(o.getUUID())) flags |= Packets.OnlineEntry.INVITED;
            PlayerClassData d = ClassManager.find(server, o.getUUID());
            boolean has = d != null && d.hasClass();
            list.add(new Packets.OnlineEntry(o.getUUID(), o.getGameProfile().getName(), has ? d.classId : "", has ? d.level : 0, flags));
            if (list.size() >= MAX_ONLINE_LIST) break;
        }
        Net.toPlayer(p, new Packets.OnlinePlayers(list));
    }

    // ------------------------------------------------------------------ helpers for the commands

    /** member of the player's party by name (case-insensitive), or null */
    static UUID findMember(ServerPlayer p, String name) {
        Party party = mgr.partyOf(p.getUUID());
        if (party == null || name == null) return null;
        for (UUID m : party.members()) if (nameOf(m).equalsIgnoreCase(name)) return m;
        return null;
    }

    static List<String> memberNames(ServerPlayer p) {
        List<String> out = new ArrayList<>();
        Party party = mgr.partyOf(p.getUUID());
        if (party != null) for (UUID m : party.members()) if (!m.equals(p.getUUID())) out.add(nameOf(m));
        return out;
    }

    /** the party id of a pending invite for the player: from the named inviter, or the only one when no name is given */
    static UUID findInvite(ServerPlayer p, String inviterName) {
        List<Invite> list = mgr.invitesFor(p.getUUID(), nowMs());
        if (list.isEmpty()) return null;
        if (inviterName == null || inviterName.isEmpty()) return list.size() == 1 ? list.get(0).partyId : null;
        for (Invite i : list) if (nameOf(i.inviter).equalsIgnoreCase(inviterName)) return i.partyId;
        return null;
    }

    static int inviteCount(ServerPlayer p) { return mgr.invitesFor(p.getUUID(), nowMs()).size(); }

    /** prints the member list as chat lines */
    static void list(ServerPlayer p) {
        Party party = mgr.partyOf(p.getUUID());
        if (party == null) {
            Msg.chat(p, "party.err.not_in_party");
            return;
        }
        Msg.chat(p, "party.cmd.list_header", party.size(), mgr.config().maxSize);
        List<UUID> order = new ArrayList<>();
        order.add(party.leader());
        for (UUID m : party.members()) if (!m.equals(party.leader())) order.add(m);
        for (UUID m : order) {
            Packets.MemberInfo mi = memberInfo(m);
            String role = m.equals(party.leader()) ? "@party.role.leader" : "@party.role.member";
            String state = mi.online ? "@party.status.online" : "@party.status.offline";
            String cls = mi.classId.isEmpty() ? "-" : "@class." + mi.classId + ".name";
            Msg.chat(p, "party.cmd.list_line", mi.name, role, state, cls, mi.level);
        }
    }

    static String lower(String s) { return s == null ? "" : s.toLowerCase(Locale.ROOT); }
}
