package com.fantasyclasses.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** UUID -> class data, stored with the overworld so it follows the world save. */
public final class ClassSavedData extends SavedData {
    public static final String NAME = "fantasyclasses_classes";

    private final Map<UUID, PlayerClassData> map = new HashMap<>();

    public static ClassSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(ClassSavedData::load, ClassSavedData::new, NAME);
    }

    public PlayerClassData find(UUID id) { return map.get(id); }

    public PlayerClassData getOrCreate(UUID id) {
        PlayerClassData d = map.get(id);
        if (d == null) {
            d = new PlayerClassData();
            map.put(id, d);
            setDirty();
        }
        return d;
    }

    public Map<UUID, PlayerClassData> all() { return map; }

    public static ClassSavedData load(CompoundTag tag) {
        ClassSavedData s = new ClassSavedData();
        ListTag list = tag.getList("players", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag e = list.getCompound(i);
            try {
                UUID id = UUID.fromString(e.getString("uuid"));
                s.map.put(id, PlayerClassData.load(e.getCompound("data")));
            } catch (IllegalArgumentException ignored) {
                // skip a damaged entry instead of losing the whole file
            }
        }
        return s;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, PlayerClassData> e : map.entrySet()) {
            CompoundTag c = new CompoundTag();
            c.putString("uuid", e.getKey().toString());
            c.put("data", e.getValue().save());
            list.add(c);
        }
        tag.put("players", list);
        return tag;
    }
}
