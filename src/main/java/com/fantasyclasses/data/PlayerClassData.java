package com.fantasyclasses.data;

import com.fantasyclasses.core.ClassType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

import java.util.HashMap;
import java.util.Map;

/**
 * Everything saved per player (keyed by UUID in {@link ClassSavedData}).
 * Unknown tags are kept in {@link #extra} so data written by newer versions (quests, promotions) is never lost.
 */
public final class PlayerClassData {
    private static final String[] KNOWN = {"class", "level", "exp", "kit", "cd", "name"};

    /** class id or null when the player has not chosen yet */
    public String classId;
    public int level = 1;
    public long exp = 0;
    public boolean kitGiven = false;
    /** skill id -> overworld game time at which it can be used again */
    public final Map<String, Long> cooldowns = new HashMap<>();
    public String name = "";
    public CompoundTag extra = new CompoundTag();

    public ClassType classType() { return ClassType.byId(classId); }

    public boolean hasClass() { return classType() != null; }

    public void clearClass() {
        classId = null;
        level = 1;
        exp = 0;
        kitGiven = false;
        cooldowns.clear();
    }

    public CompoundTag save() {
        CompoundTag t = extra.copy();
        if (classId != null) t.putString("class", classId);
        t.putInt("level", level);
        t.putLong("exp", exp);
        t.putBoolean("kit", kitGiven);
        t.putString("name", name == null ? "" : name);
        CompoundTag cd = new CompoundTag();
        for (Map.Entry<String, Long> e : cooldowns.entrySet()) cd.putLong(e.getKey(), e.getValue());
        t.put("cd", cd);
        return t;
    }

    public static PlayerClassData load(CompoundTag t) {
        PlayerClassData d = new PlayerClassData();
        if (t.contains("class", Tag.TAG_STRING)) {
            String id = t.getString("class");
            if (ClassType.byId(id) != null) d.classId = id;
        }
        d.level = Math.max(1, Math.min(com.fantasyclasses.core.Leveling.MAX_LEVEL, t.getInt("level")));
        if (!t.contains("level")) d.level = 1;
        d.exp = Math.max(0, t.getLong("exp"));
        d.kitGiven = t.getBoolean("kit");
        d.name = t.getString("name");
        if (t.contains("cd", Tag.TAG_COMPOUND)) {
            CompoundTag cd = t.getCompound("cd");
            for (String k : cd.getAllKeys()) d.cooldowns.put(k, cd.getLong(k));
        }
        CompoundTag extra = t.copy();
        for (String k : KNOWN) extra.remove(k);
        d.extra = extra;
        return d;
    }
}
