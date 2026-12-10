package com.fantasyclasses.client.screen;

import com.fantasyclasses.FantasyClasses;
import com.fantasyclasses.client.ui.FcButton;
import com.fantasyclasses.client.ui.FcScreen;
import com.fantasyclasses.client.ui.Ui;
import com.fantasyclasses.config.FcConfig;
import com.fantasyclasses.core.Lang;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.controls.KeyBindsScreen;
import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Client settings: language (Thai / English), skill bar, party list and kit tooltip. Changes apply at once, the
 * window leaves the middle of the screen free so the skill bar can be seen while it is moved.
 */
public final class SettingsScreen extends FcScreen {
    public SettingsScreen(Screen parent) {
        super(t("ui.settings.title"), parent);
        this.dimBackground = false;
        this.accent = Ui.GOLD;
    }

    @Override
    protected int wantW() { return 384; }

    @Override
    protected int wantH() { return 196; }

    @Override
    protected void computePanel() {
        super.computePanel();
        py = Math.min(py, 6);
    }

    private static void save() {
        try {
            FcConfig.CLIENT_SPEC.save();
        } catch (Throwable t) {
            FantasyClasses.LOGGER.warn("Could not save the client settings: {}", t.toString());
        }
    }

    private static String onOff(boolean v) { return v ? t("ui.on") : t("ui.off"); }

    @Override
    protected void build() {
        int pad = 10;
        int gap = 6;
        int colW = (pw - pad * 2 - gap) / 2;
        int lx = px + pad;
        int rx = lx + colW + gap;
        int y0 = py + 30;
        int rh = 20;
        int step = rh + 4;

        // ---- left column
        FcButton lang = new FcButton(lx, y0, colW, rh, "", b -> {
            String next = Lang.TH.equals(Lang.current()) ? Lang.EN : Lang.TH;
            Lang.setCurrent(next);
            FcConfig.CLIENT.language.set(next);
            save();
            rebuildWidgets();
        });
        lang.setLabel(t("ui.settings.language", t("ui.settings.lang_name")));
        addRenderableWidget(lang);
        addRenderableWidget(toggle(lx, y0 + step, colW, "ui.settings.hud", FcConfig.CLIENT.hudEnabled));
        addRenderableWidget(toggle(lx, y0 + step * 2, colW, "ui.settings.labels", FcConfig.CLIENT.showKeyLabels));
        addRenderableWidget(toggle(lx, y0 + step * 3, colW, "ui.settings.hide_empty", FcConfig.CLIENT.hideEmptySlots));
        addRenderableWidget(toggle(lx, y0 + step * 4, colW, "ui.settings.party_hud", FcConfig.CLIENT.partyHudEnabled));

        // ---- right column
        addNumber(rx, y0, colW, rh, "ui.settings.scale", true);
        addNumber(rx, y0 + step, colW, rh, "ui.settings.offset_x", false);
        addNumber(rx, y0 + step * 2, colW, rh, "ui.settings.offset_y", false);
        addRenderableWidget(toggle(rx, y0 + step * 3, colW, "ui.settings.kit_tip", FcConfig.CLIENT.showKitTooltip));
        addRenderableWidget(new FcButton(rx, y0 + step * 4, colW, rh, t("ui.settings.keys"),
                b -> minecraft.setScreen(new KeyBindsScreen(this, minecraft.options))));

        // ---- bottom
        int by = py + ph - 8 - rh;
        int bw = (pw - pad * 2 - gap) / 2;
        addRenderableWidget(new FcButton(lx, by, bw, rh, t("ui.settings.reset"), b -> {
            resetAll();
            rebuildWidgets();
        }));
        addRenderableWidget(new FcButton(lx + bw + gap, by, bw, rh, t("ui.settings.done"), b -> onClose()).primary(accent));
    }

    private FcButton toggle(int x, int y, int w, String key, ForgeConfigSpec.BooleanValue value) {
        FcButton b = new FcButton(x, y, w, 20, "", btn -> {
            value.set(!value.get());
            save();
            btn.setLabel(t(key, onOff(value.get())));
        });
        b.setLabel(t(key, onOff(value.get())));
        return b;
    }

    /** [-] value [+] ; the value button resets to the default */
    private void addNumber(int x, int y, int w, int h, String key, boolean scale) {
        int sw = 24;
        FcButton mid = new FcButton(x + sw + 2, y, w - sw * 2 - 4, h, "", null) {
            @Override
            public void onClick(double mx, double my) {
                if (scale) FcConfig.CLIENT.hudScale.set(FcConfig.CLIENT.hudScale.getDefault());
                else if (key.endsWith("x")) FcConfig.CLIENT.hudOffsetX.set(FcConfig.CLIENT.hudOffsetX.getDefault());
                else FcConfig.CLIENT.hudOffsetY.set(FcConfig.CLIENT.hudOffsetY.getDefault());
                save();
                setLabel(valueText(key, scale));
            }
        };
        mid.setLabel(valueText(key, scale));
        FcButton minus = new FcButton(x, y, sw, h, "-", b -> {
            change(key, scale, -1);
            mid.setLabel(valueText(key, scale));
        });
        FcButton plus = new FcButton(x + w - sw, y, sw, h, "+", b -> {
            change(key, scale, 1);
            mid.setLabel(valueText(key, scale));
        });
        addRenderableWidget(minus);
        addRenderableWidget(mid);
        addRenderableWidget(plus);
    }

    private static String valueText(String key, boolean scale) {
        if (scale) return t(key, Math.round(FcConfig.CLIENT.hudScale.get() * 100));
        if (key.endsWith("x")) return t(key, FcConfig.CLIENT.hudOffsetX.get());
        return t(key, FcConfig.CLIENT.hudOffsetY.get());
    }

    private static void change(String key, boolean scale, int dir) {
        if (scale) {
            double v = Math.round((FcConfig.CLIENT.hudScale.get() + dir * 0.1) * 10.0) / 10.0;
            FcConfig.CLIENT.hudScale.set(Math.max(0.5, Math.min(2.0, v)));
        } else if (key.endsWith("x")) {
            FcConfig.CLIENT.hudOffsetX.set(Math.max(-600, Math.min(600, FcConfig.CLIENT.hudOffsetX.get() + dir * 4)));
        } else {
            FcConfig.CLIENT.hudOffsetY.set(Math.max(-400, Math.min(400, FcConfig.CLIENT.hudOffsetY.get() + dir * 4)));
        }
        save();
    }

    private static void resetAll() {
        FcConfig.CLIENT.language.set(FcConfig.CLIENT.language.getDefault());
        Lang.setCurrent(FcConfig.CLIENT.language.get());
        FcConfig.CLIENT.hudEnabled.set(FcConfig.CLIENT.hudEnabled.getDefault());
        FcConfig.CLIENT.hudScale.set(FcConfig.CLIENT.hudScale.getDefault());
        FcConfig.CLIENT.hudOffsetX.set(FcConfig.CLIENT.hudOffsetX.getDefault());
        FcConfig.CLIENT.hudOffsetY.set(FcConfig.CLIENT.hudOffsetY.getDefault());
        FcConfig.CLIENT.showKeyLabels.set(FcConfig.CLIENT.showKeyLabels.getDefault());
        FcConfig.CLIENT.hideEmptySlots.set(FcConfig.CLIENT.hideEmptySlots.getDefault());
        FcConfig.CLIENT.partyHudEnabled.set(FcConfig.CLIENT.partyHudEnabled.getDefault());
        FcConfig.CLIENT.partyHudX.set(FcConfig.CLIENT.partyHudX.getDefault());
        FcConfig.CLIENT.partyHudY.set(FcConfig.CLIENT.partyHudY.getDefault());
        FcConfig.CLIENT.showKitTooltip.set(FcConfig.CLIENT.showKitTooltip.getDefault());
        save();
    }

    @Override
    protected void draw(GuiGraphics g, int mx, int my, float pt) {}

    @Override
    protected String titleText() { return Lang.t("ui.settings.title"); }
}
