package com.fantasyclasses.client.screen;

import com.fantasyclasses.FantasyClasses;
import com.fantasyclasses.client.ClientState;
import com.fantasyclasses.client.ui.FcButton;
import com.fantasyclasses.client.ui.FcScreen;
import com.fantasyclasses.client.ui.SkillPanel;
import com.fantasyclasses.client.ui.TextBox;
import com.fantasyclasses.client.ui.Ui;
import com.fantasyclasses.config.FcConfig;
import com.fantasyclasses.core.ClassType;
import com.fantasyclasses.core.Lang;
import com.fantasyclasses.core.Leveling;
import com.fantasyclasses.core.StatMath;
import com.fantasyclasses.net.Net;
import com.fantasyclasses.net.Packets;
import com.fantasyclasses.server.Kits;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Class selection (shown at the start of the game). Left: the six classes. Right: four tabs - overview, stats,
 * skills (tap an icon to read it) and the starter kit with an explanation of why it fits the class.
 */
public final class ClassSelectScreen extends FcScreen {
    private static final int TAB_OVERVIEW = 0, TAB_STATS = 1, TAB_SKILLS = 2, TAB_KIT = 3;

    private int sel;
    private int tab;
    private SkillPanel skills;
    private final TextBox overviewBox = new TextBox();
    private final TextBox kitBox = new TextBox();
    private final FcButton[] tabButtons = new FcButton[4];
    private FcButton choose;
    private List<ItemStack> kit = new ArrayList<>();
    private int kitFor = -1;

    private int listX, listY, listW, cardH, rx, rw, contentY, contentH;

    public ClassSelectScreen(Screen parent) {
        super(t("ui.select.title"), parent);
        this.pauses = true;
        this.closable = ClientState.hasClass() || !forced();
        ClassType c = ClientState.type();
        if (c != null) sel = c.ordinal();
        this.skills = new SkillPanel(ClassType.values()[sel], false);
        this.accent = Ui.opaque(ClassType.values()[sel].color);
    }

    private static boolean forced() {
        try {
            return FcConfig.SERVER.forceClassSelection.get();
        } catch (Throwable t) {
            return true;
        }
    }

    private ClassType current() { return ClassType.values()[sel]; }

    @Override
    protected int wantW() { return 452; }

    @Override
    protected int wantH() { return 258; }

    @Override
    protected void build() {
        int pad = 8;
        listW = Math.max(104, Math.min(130, pw / 3));
        listX = px + pad;
        listY = py + 34;
        int listH = py + ph - pad - listY;
        cardH = Math.max(18, Math.min(38, (listH - 5 * 3) / 6));
        rx = listX + listW + 8;
        rw = px + pw - pad - rx;
        int tabH = 17;
        String[] names = {t("ui.select.overview"), t("ui.select.stats"), t("ui.info.skills"), t("ui.select.kit")};
        int gap = 3;
        int tw = (rw - gap * 3) / 4;
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            tabButtons[i] = new FcButton(rx + i * (tw + gap), listY, tw, tabH, names[i], b -> {
                tab = idx;
                refreshTabs();
            });
            addRenderableWidget(tabButtons[i]);
        }
        contentY = listY + tabH + 6;
        int btnH = 20;
        contentH = (py + ph - pad - btnH - 6) - contentY;
        choose = new FcButton(rx, py + ph - pad - btnH, rw, btnH, chooseLabel(), b -> askConfirm());
        addRenderableWidget(choose);
        refreshTabs();
        applyClassColors();
    }

    private String chooseLabel() { return t("ui.select.choose") + ": " + t("class." + current().id + ".name"); }

    private void applyClassColors() {
        accent = Ui.opaque(current().color);
        if (choose != null) {
            choose.primary(accent);
            choose.setLabel(chooseLabel());
        }
        refreshTabs();
    }

    private void refreshTabs() {
        for (int i = 0; i < tabButtons.length; i++) {
            if (tabButtons[i] == null) continue;
            tabButtons[i].primary = i == tab;
            tabButtons[i].accent = accent;
        }
    }

    private void select(int i) {
        if (i < 0 || i >= ClassType.values().length || i == sel) return;
        sel = i;
        skills.setClass(current());
        overviewBox.reset();
        kitBox.reset();
        applyClassColors();
    }

    private void askConfirm() {
        ClassType c = current();
        String name = t("class." + c.id + ".name");
        minecraft.setScreen(new ConfirmScreen(t("ui.select.confirm_title"), t("ui.select.confirm_text", name),
                Ui.opaque(c.color), false, this, () -> {
            Net.toServer(new Packets.ChooseClass(c.id));
            closable = true;
            minecraft.setScreen(null);
        }));
    }

    private void loadKit() {
        if (kitFor == sel) return;
        kitFor = sel;
        try {
            kit = Kits.build(current());
        } catch (Throwable t) {
            FantasyClasses.LOGGER.warn("Could not build the kit preview: {}", t.toString());
            kit = new ArrayList<>();
        }
    }

    // ------------------------------------------------------------------ drawing

    @Override
    protected void draw(GuiGraphics g, int mx, int my, float pt) {
        Ui.text(g, font, Ui.fit(font, t("ui.select.subtitle"), pw - 20), px + 10, py + 21, Ui.DIM);

        ClassType[] all = ClassType.values();
        for (int i = 0; i < all.length; i++) {
            ClassType c = all[i];
            int cy = listY + i * (cardH + 3);
            boolean over = Ui.in(mx, my, listX, cy, listW, cardH);
            Ui.card(g, listX, cy, listW, cardH, over, i == sel, Ui.opaque(c.color));
            int icon = Math.min(cardH - 6, 28);
            Ui.classIcon(g, c, listX + 6, cy + (cardH - icon) / 2, icon);
            int tx = listX + 6 + icon + 5;
            int tw = listW - (tx - listX) - 3;
            String name = t("class." + c.id + ".name");
            if (cardH >= 28) {
                Ui.text(g, font, Ui.fit(font, name, tw), tx, cy + 6, i == sel ? Ui.TEXT : Ui.DIM);
                Ui.small(g, font, Ui.fit(font, c.enName, (int) (tw / 0.7F)), tx, cy + 18, 0.7F, Ui.FAINT);
            } else {
                Ui.text(g, font, Ui.fit(font, name, tw), tx, cy + (cardH - 8) / 2, i == sel ? Ui.TEXT : Ui.DIM);
            }
        }

        ClassType c = current();
        switch (tab) {
            case TAB_OVERVIEW -> drawOverview(g, c);
            case TAB_STATS -> drawStats(g, c);
            case TAB_SKILLS -> skills.render(g, font, rx, contentY, rw, contentH, mx, my);
            default -> drawKit(g, c, mx, my);
        }
    }

    private void drawOverview(GuiGraphics g, ClassType c) {
        int ac = Ui.opaque(c.color);
        Ui.classIcon(g, c, rx, contentY, 32);
        Ui.shadow(g, font, Ui.fit(font, t("class." + c.id + ".name"), rw - 40), rx + 38, contentY + 1, ac);
        Ui.text(g, font, c.enName, rx + 38, contentY + 12, Ui.FAINT);
        Ui.text(g, font, Ui.fit(font, t("class." + c.id + ".title"), rw - 40), rx + 38, contentY + 23, Ui.DIM);
        int focusH = Ui.lineHeight(font) * 2 + 6;
        int top = contentY + 38;
        int boxH = contentH - 38 - focusH;
        overviewBox.draw(g, font, t("class." + c.id + ".desc"), rx, top, rw, Math.max(20, boxH), Ui.TEXT);
        int fy = contentY + contentH - focusH + 2;
        g.fill(rx, fy - 3, rx + rw, fy - 2, Ui.BORDER);
        Ui.wrap(g, font, t("ui.select.focus") + ": " + t("class." + c.id + ".focus"), rx, fy, rw, Ui.GOLD, 2);
    }

    private void drawStats(GuiGraphics g, ClassType c) {
        int ac = Ui.opaque(c.color);
        int labelW = 0;
        for (int i = 0; i < 6; i++) labelW = Math.max(labelW, font.width(t("stat." + ClassType.STAT_IDS[i])));
        labelW = Math.min(labelW + 2, rw / 2 - 10);
        int numW = 56;
        int barX = rx + labelW + 4;
        int barW = Math.max(30, rw - labelW - numW - 8);
        int rowH = Math.max(11, Math.min(15, (contentH - 46) / 6));
        double top = 22.0;
        for (int i = 0; i < 6; i++) {
            int y = contentY + i * rowH;
            Ui.text(g, font, Ui.fit(font, t("stat." + ClassType.STAT_IDS[i]), labelW), rx, y + 1, Ui.TEXT);
            double v1 = c.stat(i, 1);
            double v30 = c.stat(i, Leveling.MAX_LEVEL);
            Ui.bar(g, barX, y + 2, barW, rowH - 5, v30 / top, Ui.withAlpha(c.color, 0x55) | 0x55000000);
            Ui.bar(g, barX, y + 2, barW, rowH - 5, v1 / top, ac);
            Ui.right(g, font, fmt(v1) + " > " + fmt(v30), rx + rw, y + 1, Ui.DIM);
        }
        int y = contentY + 6 * rowH + 6;
        double h1 = (20.0 + StatMath.maxHealthDelta(c, 1, c.stat(StatMath.VIT, 1))) / 2.0;
        double h30 = (20.0 + StatMath.maxHealthDelta(c, Leveling.MAX_LEVEL, c.stat(StatMath.VIT, Leveling.MAX_LEVEL))) / 2.0;
        Ui.text(g, font, Ui.fit(font, t("ui.stat.hp", fmt(h1), fmt(h30)), rw), rx, y, Ui.TEXT);
        y += Ui.lineHeight(font);
        if (c.critDamageBonus > 0) {
            Ui.text(g, font, t("ui.stat.crit", Math.round(c.critDamageBonus * 100)), rx, y, Ui.GOLD);
            y += Ui.lineHeight(font);
        }
        Ui.wrap(g, font, t("ui.stat.growth_note", Leveling.MAX_LEVEL), rx, y, rw, Ui.FAINT, 2);
    }

    private static String fmt(double v) {
        if (Math.abs(v - Math.rint(v)) < 0.05) return Long.toString(Math.round(v));
        return String.format(java.util.Locale.ROOT, "%.1f", v);
    }

    private void drawKit(GuiGraphics g, ClassType c, int mx, int my) {
        loadKit();
        int cols = Math.max(1, rw / 22);
        ItemStack hover = null;
        int rows = Math.max(1, (kit.size() + cols - 1) / cols);
        for (int i = 0; i < kit.size(); i++) {
            int ix = rx + (i % cols) * 22;
            int iy = contentY + (i / cols) * 22;
            boolean over = Ui.in(mx, my, ix, iy, 20, 20);
            Ui.box(g, ix, iy, 20, 20, over ? Ui.CARD_HOVER : 0xFF141827, Ui.BORDER);
            ItemStack s = kit.get(i);
            g.renderItem(s, ix + 2, iy + 2);
            g.renderItemDecorations(font, s, ix + 2, iy + 2);
            if (over) hover = s;
        }
        int top = contentY + rows * 22 + 4;
        int noteH = Ui.lineHeight(font) * 2;
        kitBox.draw(g, font, t("kit." + c.id + ".desc"), rx, top, rw, Math.max(24, contentY + contentH - top - noteH - 2), Ui.TEXT);
        Ui.wrap(g, font, t("kit.fallback"), rx, contentY + contentH - noteH, rw, Ui.FAINT, 2);
        if (hover != null) {
            final ItemStack h = hover;
            tooltip(Screen.getTooltipFromItem(minecraft, h));
        }
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        if (button != 0) return false;
        ClassType[] all = ClassType.values();
        for (int i = 0; i < all.length; i++) {
            int cy = listY + i * (cardH + 3);
            if (Ui.in(mx, my, listX, cy, listW, cardH)) {
                select(i);
                return true;
            }
        }
        if (tab == TAB_OVERVIEW && overviewBox.click(mx, my)) return true;
        if (tab == TAB_SKILLS && skills.click(mx, my)) return true;
        if (tab == TAB_KIT && kitBox.click(mx, my)) return true;
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (mx < rx) {
            select(sel + (delta < 0 ? 1 : -1));
            return true;
        }
        if (tab == TAB_OVERVIEW) overviewBox.scroll(delta);
        else if (tab == TAB_SKILLS) skills.scroll(delta);
        else if (tab == TAB_KIT) kitBox.scroll(delta);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_DOWN) {
            select(sel + 1);
            return true;
        }
        if (key == GLFW.GLFW_KEY_UP) {
            select(sel - 1);
            return true;
        }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            askConfirm();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    /** used by the screenshot tool */
    public void showTab(int t) {
        tab = Math.max(0, Math.min(3, t));
        refreshTabs();
    }

    public void showClass(int i) { select(i); }

    @Override
    protected String titleText() { return Lang.t("ui.select.title"); }
}
