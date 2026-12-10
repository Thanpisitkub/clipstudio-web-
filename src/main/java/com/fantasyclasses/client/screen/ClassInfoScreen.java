package com.fantasyclasses.client.screen;

import com.fantasyclasses.client.ClientState;
import com.fantasyclasses.client.Keys;
import com.fantasyclasses.client.ui.FcButton;
import com.fantasyclasses.client.ui.FcScreen;
import com.fantasyclasses.client.ui.SkillPanel;
import com.fantasyclasses.client.ui.Ui;
import com.fantasyclasses.core.ClassType;
import com.fantasyclasses.core.Lang;
import com.fantasyclasses.core.Leveling;
import com.fantasyclasses.net.Net;
import com.fantasyclasses.net.Packets;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

/** The class window (key O): level, class EXP, stats and every skill with its key, cooldown and unlock level. */
public final class ClassInfoScreen extends FcScreen {
    private SkillPanel skills;
    private int lx, lw, rx, rw, top, bodyH;

    public ClassInfoScreen(Screen parent) {
        super(t("ui.info.title"), parent);
        this.pauses = true;
        ClassType c = ClientState.type();
        this.skills = new SkillPanel(c, true);
        if (c != null) this.accent = Ui.opaque(c.color);
    }

    @Override
    protected int wantW() { return 430; }

    @Override
    protected int wantH() { return 250; }

    @Override
    protected void build() {
        int pad = 10;
        top = py + 30;
        lx = px + pad;
        lw = Math.max(120, Math.min(158, pw * 36 / 100));
        rx = lx + lw + 10;
        rw = px + pw - pad - rx;
        int btnH = 20;
        bodyH = py + ph - 8 - btnH - 6 - top;
        int by = py + ph - 8 - btnH;
        if (ClientState.hasClass()) {
            int bw = Math.min(96, (rw - 6) / 2);
            addRenderableWidget(new FcButton(px + pw - pad - bw, by, bw, btnH, t("ui.info.settings"), b -> minecraft.setScreen(new SettingsScreen(this))));
            addRenderableWidget(new FcButton(px + pw - pad - bw * 2 - 6, by, bw, btnH, t("ui.info.party"), b -> openParty()).primary(accent));
        } else {
            addRenderableWidget(new FcButton(px + pad, by, Math.min(190, pw - 2 * pad), btnH, t("ui.info.choose"),
                    b -> minecraft.setScreen(new ClassSelectScreen(this))).primary(accent));
        }
    }

    private void openParty() {
        Net.toServer(new Packets.RequestSync());
        minecraft.setScreen(new PartyScreen(this));
    }

    @Override
    protected void draw(GuiGraphics g, int mx, int my, float pt) {
        ClassType c = ClientState.type();
        if (c == null) {
            Ui.wrap(g, font, t("ui.info.no_class"), px + 12, py + 36, pw - 24, Ui.TEXT, 3);
            return;
        }
        int ac = Ui.opaque(c.color);
        int y = top;
        Ui.classIcon(g, c, lx, y, 32);
        Ui.shadow(g, font, Ui.fit(font, t("class." + c.id + ".name"), lw - 40), lx + 38, y + 1, ac);
        Ui.text(g, font, Ui.fit(font, c.enName, lw - 40), lx + 38, y + 12, Ui.FAINT);
        Ui.text(g, font, Ui.fit(font, t("class." + c.id + ".title"), lw - 40), lx + 38, y + 23, Ui.DIM);
        y += 38;

        Ui.small(g, font, t("ui.info.level", ClientState.level), lx, y, 1.4F, Ui.TEXT);
        y += 15;
        boolean max = ClientState.level >= Leveling.MAX_LEVEL;
        double frac = max ? 1.0 : (ClientState.expNeed <= 0 ? 0.0 : (double) ClientState.exp / ClientState.expNeed);
        Ui.bar(g, lx, y, lw, 8, frac, max ? Ui.GOLD : ac);
        y += 10;
        String exp = max ? t("ui.info.max_level") : t("ui.info.exp", ClientState.exp, ClientState.expNeed);
        Ui.text(g, font, Ui.fit(font, exp, lw), lx, y, Ui.DIM);
        y += Ui.lineHeight(font) + 3;

        // stats
        int rowH = Math.max(10, Math.min(13, (top + bodyH - y - 22) / 6));
        int labelW = 34;
        int numW = 26;
        int barX = lx + labelW + 2;
        int barW = Math.max(20, lw - labelW - numW - 6);
        for (int i = 0; i < 6; i++) {
            int yy = y + i * rowH;
            double v = i < ClientState.stats.length ? ClientState.stats[i] : 0.0;
            Ui.text(g, font, ClassType.STAT_IDS[i].toUpperCase(java.util.Locale.ROOT), lx, yy, Ui.TEXT);
            Ui.bar(g, barX, yy + 1, barW, rowH - 4, v / 22.0, ac);
            Ui.right(g, font, fmt(v), lx + lw, yy, Ui.DIM);
        }
        y += 6 * rowH + 3;
        int left = top + bodyH - y;
        if (left >= Ui.lineHeight(font) * 2) {
            Ui.wrap(g, font, t("ui.info.exp_note"), lx, y, lw, Ui.FAINT, left / Ui.lineHeight(font));
        }

        skills.render(g, font, rx, top, rw, bodyH, mx, my);
        Ui.wrap(g, font, t("ui.info.soon"), lx, py + ph - 8 - 20, Math.max(60, rx - lx - 8), Ui.FAINT, 2);
    }

    private static String fmt(double v) {
        if (Math.abs(v - Math.rint(v)) < 0.05) return Long.toString(Math.round(v));
        return String.format(java.util.Locale.ROOT, "%.1f", v);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        return button == 0 && skills.click(mx, my);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        skills.scroll(delta);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (Keys.CLASS_INFO != null && Keys.CLASS_INFO.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    protected String titleText() { return Lang.t("ui.info.title"); }
}
