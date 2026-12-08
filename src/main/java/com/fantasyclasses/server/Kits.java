package com.fantasyclasses.server;

import com.fantasyclasses.core.ClassType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * Starter kits. Items come from the supplied mods (Epic Fight, Wizards, Simply Swords) when they are installed -
 * looked up by registry id, so this mod does not depend on them - and fall back to vanilla items otherwise.
 * Stone / wood tier on purpose: a start, not a cheat. Weapons of Miracles is never used.
 */
public final class Kits {
    public static final String TAG = "FcKit";
    public static final String KATANA_TAG = "FcKatana";

    public enum Slot { MAIN, OFF, HEAD, CHEST, LEGS, FEET, INV }

    public static final class Entry {
        public final String[] candidates;
        public final int count;
        public final Slot slot;
        public final int dye;
        public final boolean katana;

        Entry(String[] candidates, int count, Slot slot, int dye, boolean katana) {
            this.candidates = candidates;
            this.count = count;
            this.slot = slot;
            this.dye = dye;
            this.katana = katana;
        }
    }

    private static Entry e(Slot slot, int count, String... ids) { return new Entry(ids, count, slot, -1, false); }

    private static Entry dyed(Slot slot, int dye, String... ids) { return new Entry(ids, 1, slot, dye, false); }

    private static Entry katana(String... ids) { return new Entry(ids, 1, Slot.MAIN, -1, true); }

    public static List<Entry> entries(ClassType c) {
        List<Entry> l = new ArrayList<>();
        switch (c) {
            case NOVICE:
                l.add(e(Slot.MAIN, 1, "epicfight:stone_longsword", "minecraft:stone_sword"));
                l.add(dyed(Slot.HEAD, 0xC8A878, "minecraft:leather_helmet"));
                l.add(dyed(Slot.CHEST, 0xC8A878, "minecraft:leather_chestplate"));
                l.add(dyed(Slot.LEGS, 0xC8A878, "minecraft:leather_leggings"));
                l.add(dyed(Slot.FEET, 0xC8A878, "minecraft:leather_boots"));
                l.add(e(Slot.INV, 8, "minecraft:bread"));
                l.add(e(Slot.INV, 16, "minecraft:torch"));
                break;
            case MAGE:
                l.add(e(Slot.MAIN, 1, "wizards:wand_novice", "minecraft:stick"));
                l.add(armorOr("wizards:wizard_robe_head", Slot.HEAD, 0x6A4FC1, "minecraft:leather_helmet"));
                l.add(armorOr("wizards:wizard_robe_chest", Slot.CHEST, 0x6A4FC1, "minecraft:leather_chestplate"));
                l.add(armorOr("wizards:wizard_robe_legs", Slot.LEGS, 0x6A4FC1, "minecraft:leather_leggings"));
                l.add(armorOr("wizards:wizard_robe_feet", Slot.FEET, 0x6A4FC1, "minecraft:leather_boots"));
                l.add(e(Slot.INV, 6, "minecraft:bread"));
                l.add(e(Slot.INV, 4, "minecraft:apple"));
                break;
            case ROGUE:
                l.add(e(Slot.MAIN, 1, "epicfight:stone_dagger", "minecraft:stone_sword"));
                l.add(e(Slot.OFF, 1, "epicfight:stone_dagger"));
                l.add(dyed(Slot.HEAD, 0x2B2B33, "minecraft:leather_helmet"));
                l.add(dyed(Slot.CHEST, 0x2B2B33, "minecraft:leather_chestplate"));
                l.add(dyed(Slot.LEGS, 0x2B2B33, "minecraft:leather_leggings"));
                l.add(dyed(Slot.FEET, 0x2B2B33, "minecraft:leather_boots"));
                l.add(e(Slot.INV, 1, "minecraft:bow"));
                l.add(e(Slot.INV, 16, "minecraft:arrow"));
                l.add(e(Slot.INV, 6, "minecraft:bread"));
                break;
            case WARRIOR:
                l.add(e(Slot.MAIN, 1, "epicfight:stone_spear", "minecraft:stone_sword"));
                l.add(e(Slot.OFF, 1, "minecraft:shield"));
                l.add(e(Slot.HEAD, 1, "minecraft:chainmail_helmet"));
                l.add(e(Slot.CHEST, 1, "minecraft:chainmail_chestplate"));
                l.add(e(Slot.LEGS, 1, "minecraft:chainmail_leggings"));
                l.add(e(Slot.FEET, 1, "minecraft:chainmail_boots"));
                l.add(e(Slot.INV, 8, "minecraft:cooked_beef"));
                break;
            case ACOLYTE:
                l.add(e(Slot.MAIN, 1, "epicfight:wooden_spear", "minecraft:wooden_sword"));
                l.add(e(Slot.OFF, 1, "minecraft:shield"));
                l.add(armorOr("epicfight:stray_hat", Slot.HEAD, 0xEDE7D0, "minecraft:leather_helmet"));
                l.add(armorOr("epicfight:stray_robe", Slot.CHEST, 0xEDE7D0, "minecraft:leather_chestplate"));
                l.add(armorOr("epicfight:stray_pants", Slot.LEGS, 0xEDE7D0, "minecraft:leather_leggings"));
                l.add(dyed(Slot.FEET, 0xEDE7D0, "minecraft:leather_boots"));
                l.add(e(Slot.INV, 6, "minecraft:bread"));
                l.add(e(Slot.INV, 4, "minecraft:golden_carrot"));
                break;
            case SAMURAI:
                l.add(katana("epicfight:stone_tachi", "simplyswords:iron_katana", "minecraft:stone_sword"));
                l.add(dyed(Slot.HEAD, 0x8E1B2D, "minecraft:leather_helmet"));
                l.add(dyed(Slot.CHEST, 0x8E1B2D, "minecraft:leather_chestplate"));
                l.add(dyed(Slot.LEGS, 0x8E1B2D, "minecraft:leather_leggings"));
                l.add(dyed(Slot.FEET, 0x8E1B2D, "minecraft:leather_boots"));
                l.add(e(Slot.INV, 6, "minecraft:cooked_salmon"));
                l.add(e(Slot.INV, 4, "minecraft:bread"));
                break;
            default:
                break;
        }
        return l;
    }

    /** a mod armor piece when installed, otherwise a dyed leather piece */
    private static Entry armorOr(String modItem, Slot slot, int dye, String vanilla) {
        return new Entry(new String[]{modItem, vanilla}, 1, slot, dye, false);
    }

    /** first candidate that exists in the registry */
    public static Item resolve(String[] candidates) {
        for (String id : candidates) {
            ResourceLocation rl = ResourceLocation.tryParse(id);
            if (rl != null && ForgeRegistries.ITEMS.containsKey(rl)) {
                Item it = ForgeRegistries.ITEMS.getValue(rl);
                if (it != null && it != Items.AIR) return it;
            }
        }
        return null;
    }

    /** the kit as ItemStacks (also used by the class selection screen to show the preview) */
    public static List<ItemStack> build(ClassType c) {
        List<ItemStack> out = new ArrayList<>();
        for (Entry en : entries(c)) {
            ItemStack s = stack(en, c);
            if (s != null) out.add(s);
        }
        return out;
    }

    public static ItemStack stack(Entry en, ClassType c) {
        Item item = resolve(en.candidates);
        if (item == null) return null;
        ItemStack s = new ItemStack(item, Math.max(1, Math.min(en.count, item.getMaxStackSize())));
        if (en.dye >= 0 && item instanceof DyeableLeatherItem dl) dl.setColor(s, en.dye);
        CompoundTag tag = s.getOrCreateTag();
        tag.putString(TAG, c.id);
        if (en.katana) tag.putBoolean(KATANA_TAG, true);
        return s;
    }

    public static void give(ServerPlayer p, ClassType c) {
        for (Entry en : entries(c)) {
            ItemStack s = stack(en, c);
            if (s == null) continue;
            boolean placed = false;
            EquipmentSlot es = switch (en.slot) {
                case MAIN -> EquipmentSlot.MAINHAND;
                case OFF -> EquipmentSlot.OFFHAND;
                case HEAD -> EquipmentSlot.HEAD;
                case CHEST -> EquipmentSlot.CHEST;
                case LEGS -> EquipmentSlot.LEGS;
                case FEET -> EquipmentSlot.FEET;
                default -> null;
            };
            if (es != null && p.getItemBySlot(es).isEmpty()) {
                p.setItemSlot(es, s);
                placed = true;
            }
            if (!placed) {
                if (!p.getInventory().add(s) && !s.isEmpty()) p.drop(s, false);
            }
        }
        p.inventoryMenu.broadcastChanges();
    }

    public static boolean isKitItem(ItemStack s) { return !s.isEmpty() && s.hasTag() && s.getTag().contains(TAG); }

    /** katana-class sword: Epic Fight tachi / uchigatana / bokken, Simply Swords katanas or the kit's own blade */
    public static boolean isKatana(ItemStack s) {
        if (s == null || s.isEmpty()) return false;
        if (s.hasTag() && s.getTag().getBoolean(KATANA_TAG)) return true;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(s.getItem());
        if (id == null) return false;
        String p = id.getPath();
        return p.contains("katana") || p.contains("tachi") || p.contains("uchigatana") || p.contains("bokken")
                || p.contains("nodachi") || p.contains("wakizashi");
    }
}
