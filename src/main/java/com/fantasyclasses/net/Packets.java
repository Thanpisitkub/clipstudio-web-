package com.fantasyclasses.net;

import com.fantasyclasses.client.ClientHandlers;
import com.fantasyclasses.server.ServerHandlers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/** All network messages. Client -> server messages are always re-validated on the server. */
public final class Packets {
    private Packets() {}

    static final int MAX_LIST = 64;

    // ===================================================================== client -> server

    /** the player picked a starting class */
    public static final class ChooseClass {
        public final String classId;

        public ChooseClass(String classId) { this.classId = classId; }

        public static void encode(ChooseClass m, FriendlyByteBuf b) { b.writeUtf(m.classId, 32); }

        public static ChooseClass decode(FriendlyByteBuf b) { return new ChooseClass(b.readUtf(32)); }

        public static void handle(ChooseClass m, Supplier<NetworkEvent.Context> c) {
            ServerPlayer p = c.get().getSender();
            if (p != null) ServerHandlers.chooseClass(p, m.classId);
        }
    }

    /** press of a skill key (slot 0-5) */
    public static final class UseSkill {
        public final int slot;

        public UseSkill(int slot) { this.slot = slot; }

        public static void encode(UseSkill m, FriendlyByteBuf b) { b.writeByte(m.slot); }

        public static UseSkill decode(FriendlyByteBuf b) { return new UseSkill(b.readByte()); }

        public static void handle(UseSkill m, Supplier<NetworkEvent.Context> c) {
            ServerPlayer p = c.get().getSender();
            if (p != null) ServerHandlers.useSkill(p, m.slot);
        }
    }

    /** the client asks for a fresh copy of its class data / party state */
    public static final class RequestSync {
        public RequestSync() {}

        public static void encode(RequestSync m, FriendlyByteBuf b) {}

        public static RequestSync decode(FriendlyByteBuf b) { return new RequestSync(); }

        public static void handle(RequestSync m, Supplier<NetworkEvent.Context> c) {
            ServerPlayer p = c.get().getSender();
            if (p != null) ServerHandlers.requestSync(p);
        }
    }

    public static final class PartyAction {
        public static final int CREATE = 0, INVITE = 1, ACCEPT = 2, DECLINE = 3, KICK = 4, TRANSFER = 5, LEAVE = 6,
                DISBAND = 7, REQUEST_ONLINE = 8, CHAT_TOGGLE = 9, CHAT = 10;

        public final int action;
        public final UUID target;
        public final String text;

        public PartyAction(int action, UUID target, String text) {
            this.action = action;
            this.target = target == null ? new UUID(0L, 0L) : target;
            this.text = text == null ? "" : text;
        }

        public static void encode(PartyAction m, FriendlyByteBuf b) {
            b.writeByte(m.action);
            b.writeUUID(m.target);
            b.writeUtf(m.text, 256);
        }

        public static PartyAction decode(FriendlyByteBuf b) {
            int a = b.readByte();
            UUID t = b.readUUID();
            String s = b.readUtf(256);
            return new PartyAction(a, t, s);
        }

        public static void handle(PartyAction m, Supplier<NetworkEvent.Context> c) {
            ServerPlayer p = c.get().getSender();
            if (p != null) ServerHandlers.partyAction(p, m.action, m.target, m.text);
        }
    }

    // ===================================================================== server -> client

    public static final class SyncClass {
        public final String classId;
        public final int level;
        public final long exp;
        public final long expNeed;
        public final int[] cooldownTicks;
        public final float[] stats;
        public final boolean unlockAll;

        public SyncClass(String classId, int level, long exp, long expNeed, int[] cooldownTicks, float[] stats, boolean unlockAll) {
            this.classId = classId == null ? "" : classId;
            this.level = level;
            this.exp = exp;
            this.expNeed = expNeed;
            this.cooldownTicks = cooldownTicks;
            this.stats = stats;
            this.unlockAll = unlockAll;
        }

        public static void encode(SyncClass m, FriendlyByteBuf b) {
            b.writeUtf(m.classId, 32);
            b.writeVarInt(m.level);
            b.writeVarLong(m.exp);
            b.writeVarLong(m.expNeed);
            b.writeVarInt(m.cooldownTicks.length);
            for (int v : m.cooldownTicks) b.writeVarInt(v);
            b.writeVarInt(m.stats.length);
            for (float v : m.stats) b.writeFloat(v);
            b.writeBoolean(m.unlockAll);
        }

        public static SyncClass decode(FriendlyByteBuf b) {
            String id = b.readUtf(32);
            int lv = b.readVarInt();
            long exp = b.readVarLong();
            long need = b.readVarLong();
            int n = Math.min(b.readVarInt(), 16);
            int[] cd = new int[n];
            for (int i = 0; i < n; i++) cd[i] = b.readVarInt();
            int sn = Math.min(b.readVarInt(), 16);
            float[] st = new float[sn];
            for (int i = 0; i < sn; i++) st[i] = b.readFloat();
            boolean ua = b.readBoolean();
            return new SyncClass(id, lv, exp, need, cd, st, ua);
        }

        public static void handle(SyncClass m, Supplier<NetworkEvent.Context> c) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHandlers.onSync(m));
        }
    }

    public static final class Cooldown {
        public final int slot;
        public final int ticks;

        public Cooldown(int slot, int ticks) { this.slot = slot; this.ticks = ticks; }

        public static void encode(Cooldown m, FriendlyByteBuf b) { b.writeByte(m.slot); b.writeVarInt(m.ticks); }

        public static Cooldown decode(FriendlyByteBuf b) { return new Cooldown(b.readByte(), b.readVarInt()); }

        public static void handle(Cooldown m, Supplier<NetworkEvent.Context> c) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHandlers.onCooldown(m));
        }
    }

    /** a translated message: type 0 = chat, 1 = action bar, 2 = chat + action bar */
    public static final class Message {
        public static final int CHAT = 0, ACTION = 1, BOTH = 2;

        public final int type;
        public final String key;
        public final String[] args;

        public Message(int type, String key, String[] args) {
            this.type = type;
            this.key = key;
            this.args = args == null ? new String[0] : args;
        }

        public static void encode(Message m, FriendlyByteBuf b) {
            b.writeByte(m.type);
            b.writeUtf(m.key, 128);
            b.writeVarInt(m.args.length);
            for (String s : m.args) b.writeUtf(s == null ? "" : s, 256);
        }

        public static Message decode(FriendlyByteBuf b) {
            int t = b.readByte();
            String k = b.readUtf(128);
            int n = Math.min(b.readVarInt(), 16);
            String[] a = new String[n];
            for (int i = 0; i < n; i++) a[i] = b.readUtf(256);
            return new Message(t, k, a);
        }

        public static void handle(Message m, Supplier<NetworkEvent.Context> c) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHandlers.onMessage(m));
        }
    }

    public static final class OpenScreen {
        public static final int CLASS_SELECT = 0, CLASS_INFO = 1, PARTY = 2;

        public final int screen;

        public OpenScreen(int screen) { this.screen = screen; }

        public static void encode(OpenScreen m, FriendlyByteBuf b) { b.writeByte(m.screen); }

        public static OpenScreen decode(FriendlyByteBuf b) { return new OpenScreen(b.readByte()); }

        public static void handle(OpenScreen m, Supplier<NetworkEvent.Context> c) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHandlers.onOpenScreen(m));
        }
    }

    public static final class MemberInfo {
        public final UUID id;
        public final String name;
        public final boolean online;
        public final String classId;
        public final int level;
        public final float hp;
        public final float maxHp;

        public MemberInfo(UUID id, String name, boolean online, String classId, int level, float hp, float maxHp) {
            this.id = id;
            this.name = name;
            this.online = online;
            this.classId = classId == null ? "" : classId;
            this.level = level;
            this.hp = hp;
            this.maxHp = maxHp;
        }
    }

    public static final class InviteInfo {
        public final UUID partyId;
        public final String inviterName;
        public final int members;
        public final int maxMembers;
        public final int secondsLeft;

        public InviteInfo(UUID partyId, String inviterName, int members, int maxMembers, int secondsLeft) {
            this.partyId = partyId;
            this.inviterName = inviterName;
            this.members = members;
            this.maxMembers = maxMembers;
            this.secondsLeft = secondsLeft;
        }
    }

    public static final class SentInvite {
        public final UUID target;
        public final String name;
        public final int secondsLeft;

        public SentInvite(UUID target, String name, int secondsLeft) {
            this.target = target;
            this.name = name;
            this.secondsLeft = secondsLeft;
        }
    }

    /** the full party picture for one player (also sent every second so the health bars stay in sync) */
    public static final class PartyState {
        public final boolean inParty;
        public final UUID partyId;
        public final UUID leader;
        public final boolean chatMode;
        public final int maxSize;
        public final List<MemberInfo> members;
        public final List<InviteInfo> invites;
        public final List<SentInvite> sent;

        public PartyState(boolean inParty, UUID partyId, UUID leader, boolean chatMode, int maxSize,
                          List<MemberInfo> members, List<InviteInfo> invites, List<SentInvite> sent) {
            this.inParty = inParty;
            this.partyId = partyId == null ? new UUID(0L, 0L) : partyId;
            this.leader = leader == null ? new UUID(0L, 0L) : leader;
            this.chatMode = chatMode;
            this.maxSize = maxSize;
            this.members = members;
            this.invites = invites;
            this.sent = sent;
        }

        public static void encode(PartyState m, FriendlyByteBuf b) {
            b.writeBoolean(m.inParty);
            b.writeUUID(m.partyId);
            b.writeUUID(m.leader);
            b.writeBoolean(m.chatMode);
            b.writeByte(m.maxSize);
            b.writeVarInt(m.members.size());
            for (MemberInfo i : m.members) {
                b.writeUUID(i.id);
                b.writeUtf(i.name, 48);
                b.writeBoolean(i.online);
                b.writeUtf(i.classId, 32);
                b.writeVarInt(i.level);
                b.writeFloat(i.hp);
                b.writeFloat(i.maxHp);
            }
            b.writeVarInt(m.invites.size());
            for (InviteInfo i : m.invites) {
                b.writeUUID(i.partyId);
                b.writeUtf(i.inviterName, 48);
                b.writeByte(i.members);
                b.writeByte(i.maxMembers);
                b.writeVarInt(i.secondsLeft);
            }
            b.writeVarInt(m.sent.size());
            for (SentInvite i : m.sent) {
                b.writeUUID(i.target);
                b.writeUtf(i.name, 48);
                b.writeVarInt(i.secondsLeft);
            }
        }

        public static PartyState decode(FriendlyByteBuf b) {
            boolean in = b.readBoolean();
            UUID pid = b.readUUID();
            UUID leader = b.readUUID();
            boolean chat = b.readBoolean();
            int max = b.readByte();
            int n = Math.min(b.readVarInt(), MAX_LIST);
            List<MemberInfo> ms = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                ms.add(new MemberInfo(b.readUUID(), b.readUtf(48), b.readBoolean(), b.readUtf(32), b.readVarInt(), b.readFloat(), b.readFloat()));
            }
            int ni = Math.min(b.readVarInt(), MAX_LIST);
            List<InviteInfo> is = new ArrayList<>();
            for (int i = 0; i < ni; i++) is.add(new InviteInfo(b.readUUID(), b.readUtf(48), b.readByte(), b.readByte(), b.readVarInt()));
            int ns = Math.min(b.readVarInt(), MAX_LIST);
            List<SentInvite> ss = new ArrayList<>();
            for (int i = 0; i < ns; i++) ss.add(new SentInvite(b.readUUID(), b.readUtf(48), b.readVarInt()));
            return new PartyState(in, pid, leader, chat, max, ms, is, ss);
        }

        public static void handle(PartyState m, Supplier<NetworkEvent.Context> c) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHandlers.onPartyState(m));
        }
    }

    /** opens the invite window on the invited player's screen */
    public static final class PartyInvite {
        public final InviteInfo info;
        /** true = a previously shown invite is gone (expired / cancelled) */
        public final boolean gone;

        public PartyInvite(InviteInfo info, boolean gone) {
            this.info = info;
            this.gone = gone;
        }

        public static void encode(PartyInvite m, FriendlyByteBuf b) {
            b.writeBoolean(m.gone);
            b.writeUUID(m.info.partyId);
            b.writeUtf(m.info.inviterName, 48);
            b.writeByte(m.info.members);
            b.writeByte(m.info.maxMembers);
            b.writeVarInt(m.info.secondsLeft);
        }

        public static PartyInvite decode(FriendlyByteBuf b) {
            boolean gone = b.readBoolean();
            InviteInfo i = new InviteInfo(b.readUUID(), b.readUtf(48), b.readByte(), b.readByte(), b.readVarInt());
            return new PartyInvite(i, gone);
        }

        public static void handle(PartyInvite m, Supplier<NetworkEvent.Context> c) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHandlers.onPartyInvite(m));
        }
    }

    public static final class PartyChat {
        public final String sender;
        public final String text;

        public PartyChat(String sender, String text) {
            this.sender = sender;
            this.text = text;
        }

        public static void encode(PartyChat m, FriendlyByteBuf b) {
            b.writeUtf(m.sender, 48);
            b.writeUtf(m.text, 256);
        }

        public static PartyChat decode(FriendlyByteBuf b) { return new PartyChat(b.readUtf(48), b.readUtf(256)); }

        public static void handle(PartyChat m, Supplier<NetworkEvent.Context> c) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHandlers.onPartyChat(m));
        }
    }

    public static final class OnlineEntry {
        public static final int IN_PARTY = 1, INVITED = 2;

        public final UUID id;
        public final String name;
        public final String classId;
        public final int level;
        public final int flags;

        public OnlineEntry(UUID id, String name, String classId, int level, int flags) {
            this.id = id;
            this.name = name;
            this.classId = classId == null ? "" : classId;
            this.level = level;
            this.flags = flags;
        }
    }

    /** list of online players for the "invite" menu */
    public static final class OnlinePlayers {
        public final List<OnlineEntry> entries;

        public OnlinePlayers(List<OnlineEntry> entries) { this.entries = entries; }

        public static void encode(OnlinePlayers m, FriendlyByteBuf b) {
            b.writeVarInt(m.entries.size());
            for (OnlineEntry e : m.entries) {
                b.writeUUID(e.id);
                b.writeUtf(e.name, 48);
                b.writeUtf(e.classId, 32);
                b.writeVarInt(e.level);
                b.writeByte(e.flags);
            }
        }

        public static OnlinePlayers decode(FriendlyByteBuf b) {
            int n = Math.min(b.readVarInt(), 512);
            List<OnlineEntry> l = new ArrayList<>();
            for (int i = 0; i < n; i++) l.add(new OnlineEntry(b.readUUID(), b.readUtf(48), b.readUtf(32), b.readVarInt(), b.readByte()));
            return new OnlinePlayers(l);
        }

        public static void handle(OnlinePlayers m, Supplier<NetworkEvent.Context> c) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHandlers.onOnlinePlayers(m));
        }
    }
}
