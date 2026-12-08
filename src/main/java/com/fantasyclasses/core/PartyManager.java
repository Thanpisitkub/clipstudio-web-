package com.fantasyclasses.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Pure party rules (no Minecraft classes): creation, invites (with expiry), kick, leader transfer, leave,
 * disband, offline handling. All times are epoch milliseconds passed in by the caller so it is fully testable.
 * Every method validates permissions itself - the server must never trust the client.
 */
public final class PartyManager {

    public enum Result {
        OK, ALREADY_IN_PARTY, NOT_IN_PARTY, NOT_LEADER, PARTY_FULL, SELF_TARGET, TARGET_IN_PARTY,
        ALREADY_INVITED, NO_INVITE, INVITE_EXPIRED, NOT_A_MEMBER, TARGET_OFFLINE, PARTY_NOT_FOUND
    }

    public static final class Config {
        public final int maxSize;
        public final long inviteMs;
        public final long leaderOfflineMs;
        public final long memberExpireMs;

        public Config(int maxSize, long inviteMs, long leaderOfflineMs, long memberExpireMs) {
            this.maxSize = Math.max(2, maxSize);
            this.inviteMs = Math.max(1000, inviteMs);
            this.leaderOfflineMs = Math.max(0, leaderOfflineMs);
            this.memberExpireMs = Math.max(0, memberExpireMs);
        }

        public static Config defaults() { return new Config(5, 60_000L, 300_000L, 72L * 3600_000L); }
    }

    public static final class Party {
        public final UUID id;
        private UUID leader;
        private final List<UUID> members = new ArrayList<>();
        public final long createdAt;

        Party(UUID id, UUID leader, long createdAt) {
            this.id = id;
            this.leader = leader;
            this.createdAt = createdAt;
            this.members.add(leader);
        }

        public UUID leader() { return leader; }
        public List<UUID> members() { return Collections.unmodifiableList(members); }
        public int size() { return members.size(); }
        public boolean has(UUID p) { return members.contains(p); }
    }

    public static final class Invite {
        public final UUID partyId;
        public final UUID inviter;
        public final UUID target;
        public final long expiresAt;

        Invite(UUID partyId, UUID inviter, UUID target, long expiresAt) {
            this.partyId = partyId;
            this.inviter = inviter;
            this.target = target;
            this.expiresAt = expiresAt;
        }
    }

    public static final class InviteRes {
        public final Result code;
        public final Invite invite;
        InviteRes(Result code, Invite invite) { this.code = code; this.invite = invite; }
    }

    public static final class CreateRes {
        public final Result code;
        public final Party party;
        CreateRes(Result code, Party party) { this.code = code; this.party = party; }
    }

    public static final class LeaveRes {
        public final Result code;
        public final UUID partyId;
        public final boolean disbanded;
        /** the new leader when the leader left and others remained, else null */
        public final UUID newLeader;
        public final List<UUID> remaining;

        LeaveRes(Result code, UUID partyId, boolean disbanded, UUID newLeader, List<UUID> remaining) {
            this.code = code;
            this.partyId = partyId;
            this.disbanded = disbanded;
            this.newLeader = newLeader;
            this.remaining = remaining;
        }
    }

    public static final class DisbandRes {
        public final Result code;
        public final List<UUID> formerMembers;
        DisbandRes(Result code, List<UUID> formerMembers) { this.code = code; this.formerMembers = formerMembers; }
    }

    public enum EventType { LEADER_AUTO_TRANSFER, MEMBER_EXPIRED, PARTY_REMOVED }

    public static final class Event {
        public final EventType type;
        public final UUID partyId;
        public final UUID player;
        public final UUID other;

        Event(EventType type, UUID partyId, UUID player, UUID other) {
            this.type = type;
            this.partyId = partyId;
            this.player = player;
            this.other = other;
        }
    }

    private final Config cfg;
    private final Map<UUID, Party> parties = new LinkedHashMap<>();
    private final Map<UUID, UUID> partyOfMember = new HashMap<>();
    private final Map<UUID, List<Invite>> invitesByTarget = new HashMap<>();
    private final Map<UUID, Long> offlineSince = new HashMap<>();

    public PartyManager(Config cfg) { this.cfg = cfg; }

    public Config config() { return cfg; }

    // ------------------------------------------------------------------ queries

    public Party partyOf(UUID player) {
        UUID pid = partyOfMember.get(player);
        return pid == null ? null : parties.get(pid);
    }

    public Party party(UUID partyId) { return parties.get(partyId); }

    public boolean isLeader(UUID player) {
        Party p = partyOf(player);
        return p != null && p.leader.equals(player);
    }

    public boolean sameParty(UUID a, UUID b) {
        if (a == null || b == null) return false;
        UUID pa = partyOfMember.get(a);
        return pa != null && pa.equals(partyOfMember.get(b));
    }

    public List<Party> allParties() { return new ArrayList<>(parties.values()); }

    public int partyCount() { return parties.size(); }

    /** pending (non expired) invites addressed to the player */
    public List<Invite> invitesFor(UUID target, long now) {
        List<Invite> list = invitesByTarget.get(target);
        List<Invite> out = new ArrayList<>();
        if (list != null) for (Invite i : list) if (i.expiresAt > now) out.add(i);
        return out;
    }

    public List<Invite> invitesFromParty(UUID partyId, long now) {
        List<Invite> out = new ArrayList<>();
        for (List<Invite> l : invitesByTarget.values())
            for (Invite i : l) if (i.partyId.equals(partyId) && i.expiresAt > now) out.add(i);
        return out;
    }

    public Long offlineSince(UUID player) { return offlineSince.get(player); }

    // ------------------------------------------------------------------ creation

    public CreateRes create(UUID player, long now) {
        if (partyOfMember.containsKey(player)) return new CreateRes(Result.ALREADY_IN_PARTY, partyOf(player));
        Party p = new Party(UUID.randomUUID(), player, now);
        parties.put(p.id, p);
        partyOfMember.put(player, p.id);
        // a player who creates a party no longer needs pending invites
        invitesByTarget.remove(player);
        return new CreateRes(Result.OK, p);
    }

    // ------------------------------------------------------------------ invites

    public InviteRes invite(UUID inviter, UUID target, long now) {
        Party p = partyOf(inviter);
        if (p == null) return new InviteRes(Result.NOT_IN_PARTY, null);
        if (!p.leader.equals(inviter)) return new InviteRes(Result.NOT_LEADER, null);
        if (inviter.equals(target)) return new InviteRes(Result.SELF_TARGET, null);
        if (partyOfMember.containsKey(target)) return new InviteRes(Result.TARGET_IN_PARTY, null);
        if (p.size() >= cfg.maxSize) return new InviteRes(Result.PARTY_FULL, null);
        purgeExpiredFor(target, now);
        List<Invite> list = invitesByTarget.get(target);
        if (list != null) for (Invite i : list) if (i.partyId.equals(p.id)) return new InviteRes(Result.ALREADY_INVITED, i);
        Invite inv = new Invite(p.id, inviter, target, now + cfg.inviteMs);
        invitesByTarget.computeIfAbsent(target, k -> new ArrayList<>()).add(inv);
        return new InviteRes(Result.OK, inv);
    }

    public Result accept(UUID target, UUID partyId, long now) {
        if (partyOfMember.containsKey(target)) return Result.ALREADY_IN_PARTY;
        Invite inv = findInvite(target, partyId);
        if (inv == null) return Result.NO_INVITE;
        if (inv.expiresAt <= now) {
            removeInvite(inv);
            return Result.INVITE_EXPIRED;
        }
        Party p = parties.get(partyId);
        if (p == null) {
            removeInvite(inv);
            return Result.PARTY_NOT_FOUND;
        }
        if (p.size() >= cfg.maxSize) {
            removeInvite(inv);
            return Result.PARTY_FULL;
        }
        p.members.add(target);
        partyOfMember.put(target, p.id);
        invitesByTarget.remove(target);
        offlineSince.remove(target);
        return Result.OK;
    }

    /** returns the declined invite (so the caller can tell the inviter) or null */
    public Invite decline(UUID target, UUID partyId) {
        Invite inv = findInvite(target, partyId);
        if (inv != null) removeInvite(inv);
        return inv;
    }

    /** removes and returns every invite that has expired; the caller may notify inviters */
    public List<Invite> expireInvites(long now) {
        List<Invite> expired = new ArrayList<>();
        Iterator<Map.Entry<UUID, List<Invite>>> it = invitesByTarget.entrySet().iterator();
        while (it.hasNext()) {
            List<Invite> l = it.next().getValue();
            Iterator<Invite> li = l.iterator();
            while (li.hasNext()) {
                Invite i = li.next();
                if (i.expiresAt <= now) {
                    expired.add(i);
                    li.remove();
                }
            }
            if (l.isEmpty()) it.remove();
        }
        return expired;
    }

    private void purgeExpiredFor(UUID target, long now) {
        List<Invite> l = invitesByTarget.get(target);
        if (l == null) return;
        l.removeIf(i -> i.expiresAt <= now);
        if (l.isEmpty()) invitesByTarget.remove(target);
    }

    private Invite findInvite(UUID target, UUID partyId) {
        List<Invite> l = invitesByTarget.get(target);
        if (l == null) return null;
        for (Invite i : l) if (i.partyId.equals(partyId)) return i;
        return null;
    }

    private void removeInvite(Invite inv) {
        List<Invite> l = invitesByTarget.get(inv.target);
        if (l == null) return;
        l.remove(inv);
        if (l.isEmpty()) invitesByTarget.remove(inv.target);
    }

    private void removeInvitesOfParty(UUID partyId) {
        Iterator<Map.Entry<UUID, List<Invite>>> it = invitesByTarget.entrySet().iterator();
        while (it.hasNext()) {
            List<Invite> l = it.next().getValue();
            l.removeIf(i -> i.partyId.equals(partyId));
            if (l.isEmpty()) it.remove();
        }
    }

    // ------------------------------------------------------------------ management

    public Result kick(UUID leader, UUID target) {
        Party p = partyOf(leader);
        if (p == null) return Result.NOT_IN_PARTY;
        if (!p.leader.equals(leader)) return Result.NOT_LEADER;
        if (leader.equals(target)) return Result.SELF_TARGET;
        if (!p.has(target)) return Result.NOT_A_MEMBER;
        p.members.remove(target);
        partyOfMember.remove(target);
        offlineSince.remove(target);
        return Result.OK;
    }

    public Result transferLeader(UUID leader, UUID newLeader, Predicate<UUID> online) {
        Party p = partyOf(leader);
        if (p == null) return Result.NOT_IN_PARTY;
        if (!p.leader.equals(leader)) return Result.NOT_LEADER;
        if (leader.equals(newLeader)) return Result.SELF_TARGET;
        if (!p.has(newLeader)) return Result.NOT_A_MEMBER;
        if (online != null && !online.test(newLeader)) return Result.TARGET_OFFLINE;
        p.leader = newLeader;
        return Result.OK;
    }

    public LeaveRes leave(UUID player, Predicate<UUID> online) {
        Party p = partyOf(player);
        if (p == null) return new LeaveRes(Result.NOT_IN_PARTY, null, false, null, Collections.emptyList());
        p.members.remove(player);
        partyOfMember.remove(player);
        offlineSince.remove(player);
        if (p.members.isEmpty()) {
            parties.remove(p.id);
            removeInvitesOfParty(p.id);
            return new LeaveRes(Result.OK, p.id, true, null, Collections.emptyList());
        }
        UUID newLeader = null;
        if (p.leader.equals(player)) {
            newLeader = pickNewLeader(p, online);
            p.leader = newLeader;
        }
        return new LeaveRes(Result.OK, p.id, false, newLeader, new ArrayList<>(p.members));
    }

    public DisbandRes disband(UUID leader) {
        Party p = partyOf(leader);
        if (p == null) return new DisbandRes(Result.NOT_IN_PARTY, Collections.emptyList());
        if (!p.leader.equals(leader)) return new DisbandRes(Result.NOT_LEADER, Collections.emptyList());
        List<UUID> former = new ArrayList<>(p.members);
        removeParty(p);
        return new DisbandRes(Result.OK, former);
    }

    private void removeParty(Party p) {
        for (UUID m : p.members) {
            partyOfMember.remove(m);
            offlineSince.remove(m);
        }
        parties.remove(p.id);
        removeInvitesOfParty(p.id);
    }

    private UUID pickNewLeader(Party p, Predicate<UUID> online) {
        if (online != null) for (UUID m : p.members) if (online.test(m)) return m;
        return p.members.get(0);
    }

    // ------------------------------------------------------------------ offline handling

    public void markOffline(UUID player, long now) {
        if (partyOfMember.containsKey(player)) offlineSince.putIfAbsent(player, now);
    }

    public void markOnline(UUID player) { offlineSince.remove(player); }

    /**
     * Periodic housekeeping: if a leader has been offline long enough the leadership moves to an online member;
     * members offline for too long are removed (0 = never). Returns what happened so the service can notify.
     */
    public List<Event> tickOffline(long now, Predicate<UUID> online) {
        List<Event> events = new ArrayList<>();
        for (Party p : new ArrayList<>(parties.values())) {
            if (!parties.containsKey(p.id)) continue;
            // 1) members offline too long are removed
            if (cfg.memberExpireMs > 0) {
                for (UUID m : new ArrayList<>(p.members)) {
                    Long since = offlineSince.get(m);
                    if (since != null && now - since >= cfg.memberExpireMs && !(online != null && online.test(m))) {
                        p.members.remove(m);
                        partyOfMember.remove(m);
                        offlineSince.remove(m);
                        events.add(new Event(EventType.MEMBER_EXPIRED, p.id, m, null));
                        if (p.members.isEmpty()) {
                            parties.remove(p.id);
                            removeInvitesOfParty(p.id);
                            events.add(new Event(EventType.PARTY_REMOVED, p.id, null, null));
                            break;
                        }
                        if (p.leader.equals(m)) p.leader = pickNewLeader(p, online);
                    }
                }
                if (!parties.containsKey(p.id)) continue;
            }
            // 2) offline leader -> online member
            Long since = offlineSince.get(p.leader);
            if (since != null && now - since >= cfg.leaderOfflineMs && !(online != null && online.test(p.leader))) {
                UUID candidate = null;
                for (UUID m : p.members) if (!m.equals(p.leader) && online != null && online.test(m)) { candidate = m; break; }
                if (candidate != null) {
                    UUID old = p.leader;
                    p.leader = candidate;
                    events.add(new Event(EventType.LEADER_AUTO_TRANSFER, p.id, old, candidate));
                }
            }
        }
        return events;
    }

    // ------------------------------------------------------------------ persistence helpers

    /** re-creates a party from saved data (members must be non empty and contain the leader) */
    public Party restore(UUID id, UUID leader, List<UUID> members, long createdAt) {
        List<UUID> clean = new ArrayList<>();
        for (UUID m : members) if (m != null && !clean.contains(m) && !partyOfMember.containsKey(m)) clean.add(m);
        if (clean.isEmpty()) return null;
        if (!clean.contains(leader)) leader = clean.get(0);
        Party p = new Party(id, leader, createdAt);
        p.members.clear();
        // keep the saved order but the leader must be in the list
        p.members.addAll(clean);
        parties.put(id, p);
        for (UUID m : clean) partyOfMember.put(m, id);
        return p;
    }

    public void restoreOffline(UUID player, long since) {
        if (partyOfMember.containsKey(player)) offlineSince.put(player, since);
    }

    public Map<UUID, Long> offlineSnapshot() { return new HashMap<>(offlineSince); }
}
