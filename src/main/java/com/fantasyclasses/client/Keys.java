package com.fantasyclasses.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;

/** Key bindings. The defaults can be changed by the player in Options > Controls (category "Fantasy Classes"). */
public final class Keys {
    public static final String CATEGORY = "key.categories.fantasyclasses";
    public static final int[] DEFAULTS = {
            InputConstants.KEY_Z, InputConstants.KEY_X, InputConstants.KEY_C,
            InputConstants.KEY_H, InputConstants.KEY_J, InputConstants.KEY_K};

    public static final KeyMapping[] SKILL = new KeyMapping[6];
    public static KeyMapping CLASS_INFO;
    public static KeyMapping PARTY;

    private Keys() {}

    public static void register(RegisterKeyMappingsEvent e) {
        for (int i = 0; i < SKILL.length; i++) {
            SKILL[i] = new KeyMapping("key.fantasyclasses.skill_" + (i + 1), KeyConflictContext.IN_GAME,
                    InputConstants.Type.KEYSYM, DEFAULTS[i], CATEGORY);
            e.register(SKILL[i]);
        }
        CLASS_INFO = new KeyMapping("key.fantasyclasses.class_info", KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM, InputConstants.KEY_O, CATEGORY);
        e.register(CLASS_INFO);
        PARTY = new KeyMapping("key.fantasyclasses.party", KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM, InputConstants.KEY_Y, CATEGORY);
        e.register(PARTY);
    }

    /** short text for the label above a skill slot ("Z", "LMB", "M4", ...) */
    public static String label(KeyMapping k) {
        if (k == null) return "?";
        try {
            if (k.isUnbound()) return "-";
            InputConstants.Key key = k.getKey();
            if (key.getType() == InputConstants.Type.MOUSE) {
                int v = key.getValue();
                switch (v) {
                    case 0: return "LMB";
                    case 1: return "RMB";
                    case 2: return "MMB";
                    default: return "M" + (v + 1);
                }
            }
            String s = key.getDisplayName().getString();
            if (s == null || s.isEmpty()) return "?";
            s = s.replace("Keypad ", "Num").replace("Left ", "L").replace("Right ", "R").replace(" ", "");
            if (s.length() > 5) s = s.substring(0, 5);
            return s.length() == 1 ? s.toUpperCase(java.util.Locale.ROOT) : s;
        } catch (Throwable t) {
            return "?";
        }
    }
}
