package com.fantasyclasses.client.ui;

import com.fantasyclasses.FantasyClasses;
import com.fantasyclasses.core.ClassType;
import com.fantasyclasses.core.SkillType;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Drawing helpers and the colour palette shared by every window of the mod. */
public final class Ui {
    // ---- palette (ARGB)
    public static final int DIM_BG = 0xC0070910;
    public static final int PANEL = 0xF0171B29;
    public static final int CARD = 0xFF222940;
    public static final int CARD_HOVER = 0xFF2E3859;
    public static final int CARD_SELECTED = 0xFF34406A;
    public static final int BORDER = 0xFF3A4465;
    public static final int TEXT = 0xFFEEF1F8;
    public static final int DIM = 0xFFA9B2C8;
    public static final int FAINT = 0xFF76809C;
    public static final int GOLD = 0xFFE9BE55;
    public static final int GOOD = 0xFF62D391;
    public static final int BAD = 0xFFEB6A72;
    public static final int BLUE = 0xFF6FAEFF;

    private static final Map<String, ResourceLocation> ICONS = new HashMap<>();

    private Ui() {}

    // ------------------------------------------------------------------ colours

    public static int opaque(int rgb) { return 0xFF000000 | (rgb & 0xFFFFFF); }

    public static int shade(int argb, float f) {
        int a = (argb >>> 24) & 0xFF;
        int r = Math.min(255, Math.round(((argb >> 16) & 0xFF) * f));
        int g = Math.min(255, Math.round(((argb >> 8) & 0xFF) * f));
        int b = Math.min(255, Math.round((argb & 0xFF) * f));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static int mix(int a, int b, float t) {
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        int r = Math.round(ar + (br - ar) * t), g = Math.round(ag + (bg - ag) * t), bl = Math.round(ab + (bb - ab) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    public static int withAlpha(int rgb, int alpha) { return ((alpha & 0xFF) << 24) | (rgb & 0xFFFFFF); }

    public static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ------------------------------------------------------------------ shapes

    public static void box(GuiGraphics g, int x, int y, int w, int h, int fill, int border) {
        if (w <= 0 || h <= 0) return;
        g.fill(x, y, x + w, y + h, border);
        if (w > 2 && h > 2) g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
    }

    /** window panel: dark body, thin border, 2 px accent line on top */
    public static void panel(GuiGraphics g, int x, int y, int w, int h, int accent) {
        box(g, x, y, w, h, PANEL, BORDER);
        g.fill(x + 1, y + 1, x + w - 1, y + 3, accent);
    }

    public static void card(GuiGraphics g, int x, int y, int w, int h, boolean hover, boolean selected, int accent) {
        int fill = selected ? CARD_SELECTED : hover ? CARD_HOVER : CARD;
        box(g, x, y, w, h, fill, selected ? accent : BORDER);
        if (selected) g.fill(x + 1, y + 1, x + 3, y + h - 1, accent);
    }

    public static void bar(GuiGraphics g, int x, int y, int w, int h, double frac, int color) {
        g.fill(x, y, x + w, y + h, 0xFF0C0F18);
        int fw = (int) Math.round((w - 2) * Math.max(0.0, Math.min(1.0, frac)));
        if (fw > 0) g.fill(x + 1, y + 1, x + 1 + fw, y + h - 1, color);
        g.fill(x, y, x + w, y + 1, 0x33FFFFFF);
    }

    // ------------------------------------------------------------------ text

    public static void text(GuiGraphics g, Font f, String s, int x, int y, int color) {
        g.drawString(f, s, x, y, color, false);
    }

    public static void shadow(GuiGraphics g, Font f, String s, int x, int y, int color) {
        g.drawString(f, s, x, y, color, true);
    }

    public static void center(GuiGraphics g, Font f, String s, int cx, int y, int color) {
        g.drawString(f, s, cx - f.width(s) / 2, y, color, false);
    }

    public static void right(GuiGraphics g, Font f, String s, int rx, int y, int color) {
        g.drawString(f, s, rx - f.width(s), y, color, false);
    }

    /** text scaled by {@code scale} (the position is the top-left corner in screen pixels) */
    public static void small(GuiGraphics g, Font f, String s, float x, float y, float scale, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1.0F);
        g.drawString(f, s, 0, 0, color, false);
        g.pose().popPose();
    }

    public static float smallWidth(Font f, String s, float scale) { return f.width(s) * scale; }

    /** shortens the text with "..." so that it fits in {@code w} pixels */
    public static String fit(Font f, String s, int w) {
        if (s == null) return "";
        if (f.width(s) <= w) return s;
        String dots = "...";
        int dw = f.width(dots);
        if (w <= dw) return "";
        return f.plainSubstrByWidth(s, w - dw) + dots;
    }

    public static List<FormattedCharSequence> split(Font f, String s, int w) {
        return f.split(Component.literal(s == null ? "" : s), Math.max(8, w));
    }

    /** draws wrapped text and returns the number of lines drawn (maxLines < 0 = unlimited) */
    public static int wrap(GuiGraphics g, Font f, String s, int x, int y, int w, int color, int maxLines) {
        List<FormattedCharSequence> lines = split(f, s, w);
        int n = 0;
        for (FormattedCharSequence l : lines) {
            if (maxLines >= 0 && n >= maxLines) break;
            g.drawString(f, l, x, y + n * (f.lineHeight + 1), color, false);
            n++;
        }
        return n;
    }

    public static int lineHeight(Font f) { return f.lineHeight + 1; }

    // ------------------------------------------------------------------ icons

    private static ResourceLocation icon(String folder, String id) {
        String key = folder + "/" + id;
        ResourceLocation rl = ICONS.get(key);
        if (rl == null) {
            rl = new ResourceLocation(FantasyClasses.MODID, "textures/" + folder + "/" + id + ".png");
            ICONS.put(key, rl);
        }
        return rl;
    }

    /** 32x32 skill icon drawn at {@code size} pixels */
    public static void skillIcon(GuiGraphics g, SkillType s, int x, int y, int size, boolean dark) {
        if (dark) g.setColor(0.38F, 0.38F, 0.44F, 1.0F);
        g.blit(icon("skill", s.id), x, y, size, size, 0.0F, 0.0F, 32, 32, 32, 32);
        if (dark) g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    public static void classIcon(GuiGraphics g, ClassType c, int x, int y, int size) {
        g.blit(icon("class", c.id), x, y, size, size, 0.0F, 0.0F, 32, 32, 32, 32);
    }
}
