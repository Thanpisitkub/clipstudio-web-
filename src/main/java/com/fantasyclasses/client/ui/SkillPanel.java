package com.fantasyclasses.client.ui;

import com.fantasyclasses.client.ClientState;
import com.fantasyclasses.client.Keys;
import com.fantasyclasses.core.ClassType;
import com.fantasyclasses.core.Lang;
import com.fantasyclasses.core.SkillType;
import com.fantasyclasses.core.Leveling;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/**
 * Icon grid of a class's skills (passives first, then the 6 key slots) with a detail box under it.
 * The detail text is split into pages when it does not fit, so it also works on small screens.
 */
public final class SkillPanel {
    private static final int CELL = 26;
    private static final int GAP = 4;

    private ClassType cls;
    private List<SkillType> skills = new ArrayList<>();
    private int sel;
    private int page;
    private int pages = 1;
    /** whether the level / cooldown state of the local player is shown (class info window) */
    private final boolean live;

    // geometry of the last frame (for clicks)
    private int gx, gy, gw, gcols;
    private int prevX, prevY, nextX, nextY;
    private boolean hasPager;

    public SkillPanel(ClassType cls, boolean live) {
        this.live = live;
        setClass(cls);
    }

    public void setClass(ClassType c) {
        this.cls = c;
        this.skills = new ArrayList<>();
        if (c != null) {
            skills.addAll(c.passives());
            skills.addAll(c.actives());
        }
        this.sel = 0;
        this.page = 0;
    }

    public SkillType selected() { return sel >= 0 && sel < skills.size() ? skills.get(sel) : null; }

    public int rows(int w) {
        int cols = Math.max(1, (w + GAP) / (CELL + GAP));
        return (skills.size() + cols - 1) / cols;
    }

    public int gridHeight(int w) { return rows(w) * (CELL + GAP); }

    public void render(GuiGraphics g, Font f, int x, int y, int w, int h, int mx, int my) {
        if (cls == null) return;
        gx = x;
        gy = y;
        gw = w;
        gcols = Math.max(1, (w + GAP) / (CELL + GAP));
        int accent = Ui.opaque(cls.color);
        SkillType hover = null;
        for (int i = 0; i < skills.size(); i++) {
            SkillType s = skills.get(i);
            int cx = x + (i % gcols) * (CELL + GAP);
            int cy = y + (i / gcols) * (CELL + GAP);
            boolean over = Ui.in(mx, my, cx, cy, CELL, CELL);
            if (over) hover = s;
            boolean locked = live && !ClientState.unlocked(s);
            Ui.card(g, cx, cy, CELL, CELL, over, i == sel, s.active ? Ui.GOLD : Ui.BLUE);
            Ui.skillIcon(g, s, cx + 3, cy + 3, 20, locked);
            if (s.active) {
                Ui.small(g, f, Keys.label(Keys.SKILL[Math.min(5, s.order)]), cx + 2, cy + CELL - 8, 0.6F, Ui.TEXT);
            } else {
                Ui.small(g, f, "P", cx + CELL - 7, cy + CELL - 8, 0.6F, Ui.BLUE);
            }
            if (locked || (!live && s.unlock > 1)) {
                Ui.small(g, f, "Lv." + s.unlock, cx + CELL - 16, cy + 2, 0.6F, locked ? Ui.BAD : Ui.DIM);
            }
        }
        int dy = y + gridHeight(w) + 2;
        int dh = h - (dy - y);
        if (dh < 24) return;
        SkillType s = selected();
        if (s == null) return;
        Ui.box(g, x, dy, w, dh, 0xFF141827, Ui.BORDER);
        int tx = x + 6, ty = dy + 5, tw = w - 12;
        Ui.text(g, f, Lang.t(s.nameKey()), tx, ty, accent);
        String en = s.enName;
        if (!en.equalsIgnoreCase(Lang.t(s.nameKey()))) {
            Ui.right(g, f, en, x + w - 6, ty, Ui.FAINT);
        }
        ty += Ui.lineHeight(f) + 1;
        Ui.text(g, f, Ui.fit(f, tagLine(s), tw), tx, ty, Ui.DIM);
        ty += Ui.lineHeight(f) + 3;

        List<FormattedCharSequence> lines = textLines(f, s, tw);
        int visible = Math.max(1, (dy + dh - 4 - ty) / Ui.lineHeight(f));
        hasPager = lines.size() > visible;
        if (hasPager) visible = Math.max(1, visible - 1);
        pages = Math.max(1, (lines.size() + visible - 1) / visible);
        if (page >= pages) page = pages - 1;
        for (int i = 0; i < visible; i++) {
            int idx = page * visible + i;
            if (idx >= lines.size()) break;
            g.drawString(f, lines.get(idx), tx, ty + i * Ui.lineHeight(f), Ui.TEXT, false);
        }
        if (hasPager) {
            int by = dy + dh - 13;
            prevX = x + w - 52;
            nextX = x + w - 16;
            prevY = nextY = by;
            String pg = (page + 1) + "/" + pages;
            Ui.center(g, f, pg, x + w - 30, by + 2, Ui.DIM);
            Ui.box(g, prevX, by, 14, 12, page > 0 ? 0xFF283050 : 0xFF1B2030, Ui.BORDER);
            Ui.center(g, f, "<", prevX + 7, by + 2, page > 0 ? Ui.TEXT : Ui.FAINT);
            Ui.box(g, nextX, by, 14, 12, page < pages - 1 ? 0xFF283050 : 0xFF1B2030, Ui.BORDER);
            Ui.center(g, f, ">", nextX + 7, by + 2, page < pages - 1 ? Ui.TEXT : Ui.FAINT);
        }
    }

    private String tagLine(SkillType s) {
        StringBuilder sb = new StringBuilder();
        if (s.active) {
            sb.append(Lang.t("ui.active"));
            sb.append(" · ").append(Lang.t("ui.key_line", Keys.label(Keys.SKILL[Math.min(5, s.order)])));
            sb.append(" · ").append(Lang.t("ui.cooldown_line", cooldownText(s)));
        } else {
            sb.append(Lang.t("ui.passive"));
        }
        if (s.unlock > 1) sb.append(" · ").append(Lang.t("ui.unlock_at", s.unlock));
        return sb.toString();
    }

    private String cooldownText(SkillType s) {
        double sec = live ? ClientState.expectedCooldown(s) / 20.0 : s.cooldownSec;
        if (Math.abs(sec - Math.rint(sec)) < 0.05) return Long.toString(Math.round(sec));
        return String.format(java.util.Locale.ROOT, "%.1f", sec);
    }

    private List<FormattedCharSequence> textLines(Font f, SkillType s, int w) {
        StringBuilder sb = new StringBuilder(Lang.t(s.descKey()));
        String how = Lang.t("skill." + s.id + ".how");
        if (how != null && !how.startsWith("skill.")) {
            sb.append("\n").append(Lang.t("ui.how_to")).append(": ").append(how);
        }
        return Ui.split(f, sb.toString(), w);
    }

    /** returns true when the click was used */
    public boolean click(double mx, double my) {
        if (cls == null) return false;
        if (hasPager) {
            if (Ui.in(mx, my, prevX, prevY, 14, 12)) {
                if (page > 0) page--;
                return true;
            }
            if (Ui.in(mx, my, nextX, nextY, 14, 12)) {
                if (page < pages - 1) page++;
                return true;
            }
        }
        for (int i = 0; i < skills.size(); i++) {
            int cx = gx + (i % gcols) * (CELL + GAP);
            int cy = gy + (i / gcols) * (CELL + GAP);
            if (Ui.in(mx, my, cx, cy, CELL, CELL)) {
                if (sel != i) page = 0;
                sel = i;
                return true;
            }
        }
        return false;
    }

    public void scroll(double delta) {
        if (!hasPager) return;
        if (delta < 0 && page < pages - 1) page++;
        else if (delta > 0 && page > 0) page--;
    }

    /** current level based power text is not shown here: skills are described in the language tables */
    public static int tierOf(int level) { return Leveling.tier(level); }
}
