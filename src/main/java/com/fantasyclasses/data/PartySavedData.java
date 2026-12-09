package com.fantasyclasses.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Saved parties (stored with the overworld). The data object only keeps the last loaded tag; what is written on save
 * comes from the live party manager through {@link #source}, so the file is always current.
 */
public final class PartySavedData extends SavedData {
    public static final String NAME = "fantasyclasses_parties";

    /** one saved party */
    public static final class SavedParty {
        public final UUID id;
        public final UUID leader;
        public final long createdAt;
        public final List<UUID> members;

        public SavedParty(UUID id, UUID leader, long createdAt, List<UUID> members) {
            this.id = id;
            this.leader = leader;
            this.createdAt = createdAt;
            this.members = members;
        }
    }

    /** everything that is stored */
    public static final class Snapshot {
        public final List<SavedParty> parties = new ArrayList<>();
        public final Map<UUID, Long> offlineSince = new HashMap<>();
        public final Map<UUID, String> names = new HashMap<>();
    }

    private Snapshot loaded = new Snapshot();
    private Supplier<Snapshot> source;

    public static PartySavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(PartySavedData::load, PartySavedData::new, NAME);
    }

    /** the snapshot read from disk (used once when the server starts) */
    public Snapshot loaded() { return loaded; }

    /** where the live data comes from while the server runs (null again when it stops) */
    public void setSource(Supplier<Snapshot> source) { this.source = source; }

    // ------------------------------------------------------------------ nbt

    public static PartySavedData load(CompoundTag tag) {
        PartySavedData d = new PartySavedData();
        Snapshot s = d.loaded;
        ListTag parties = tag.getList("parties", Tag.TAG_COMPOUND);
        for (int i = 0; i < parties.size(); i++) {
            try {
                CompoundTag t = parties.getCompound(i);
                UUID id = NbtUtils.loadUUID(t.get("id"));
                UUID leader = NbtUtils.loadUUID(t.get("leader"));
                long created = t.getLong("created");
                List<UUID> members = new ArrayList<>();
                ListTag ml = t.getList("members", Tag.TAG_INT_ARRAY);
                for (int k = 0; k < ml.size(); k++) members.add(NbtUtils.loadUUID(ml.get(k)));
                s.parties.add(new SavedParty(id, leader, created, members));
            } catch (RuntimeException ignored) {
                // a damaged entry must not cost the other parties
            }
        }
        ListTag off = tag.getList("offline", Tag.TAG_COMPOUND);
        for (int i = 0; i < off.size(); i++) {
            try {
                CompoundTag t = off.getCompound(i);
                s.offlineSince.put(NbtUtils.loadUUID(t.get("id")), t.getLong("since"));
            } catch (RuntimeException ignored) {
                // skip
            }
        }
        ListTag names = tag.getList("names", Tag.TAG_COMPOUND);
        for (int i = 0; i < names.size(); i++) {
            try {
                CompoundTag t = names.getCompound(i);
                s.names.put(NbtUtils.loadUUID(t.get("id")), t.getString("name"));
            } catch (RuntimeException ignored) {
                // skip
            }
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        Snapshot s = source != null ? source.get() : loaded;
        ListTag parties = new ListTag();
        for (SavedParty p : s.parties) {
            CompoundTag t = new CompoundTag();
            t.put("id", NbtUtils.createUUID(p.id));
            t.put("leader", NbtUtils.createUUID(p.leader));
            t.putLong("created", p.createdAt);
            ListTag ml = new ListTag();
            for (UUID m : p.members) ml.add(NbtUtils.createUUID(m));
            t.put("members", ml);
            parties.add(t);
        }
        tag.put("parties", parties);
        ListTag off = new ListTag();
        for (Map.Entry<UUID, Long> e : s.offlineSince.entrySet()) {
            CompoundTag t = new CompoundTag();
            t.put("id", NbtUtils.createUUID(e.getKey()));
            t.putLong("since", e.getValue());
            off.add(t);
        }
        tag.put("offline", off);
        ListTag names = new ListTag();
        for (Map.Entry<UUID, String> e : s.names.entrySet()) {
            CompoundTag t = new CompoundTag();
            t.put("id", NbtUtils.createUUID(e.getKey()));
            t.putString("name", e.getValue());
            names.add(t);
        }
        tag.put("names", names);
        return tag;
    }
}
