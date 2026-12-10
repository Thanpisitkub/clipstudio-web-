package com.fantasyclasses.client.screen;

import com.fantasyclasses.client.ui.FcButton;
import com.fantasyclasses.client.ui.FcScreen;
import com.fantasyclasses.client.ui.Ui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

/** Small yes / no dialog. "No" and ESC return to the previous window. */
public final class ConfirmScreen extends FcScreen {
    private final String message;
    private final Runnable onYes;
    private final boolean danger;

    public ConfirmScreen(String title, String message, int accentColor, boolean danger, Screen parent, Runnable onYes) {
        super(title, parent);
        this.message = message;
        this.onYes = onYes;
        this.danger = danger;
        this.accent = accentColor;
    }

    @Override
    protected int wantW() { return 270; }

    @Override
    protected int wantH() { return 112; }

    @Override
    protected void build() {
        int bw = (pw - 30) / 2;
        FcButton yes = new FcButton(px + 10, py + ph - 30, bw, 20, t("ui.yes"), b -> {
            Runnable r = onYes;
            onClose();
            if (r != null) r.run();
        });
        if (danger) yes.danger();
        else yes.primary(accent);
        addRenderableWidget(yes);
        addRenderableWidget(new FcButton(px + pw - 10 - bw, py + ph - 30, bw, 20, t("ui.no"), b -> onClose()));
    }

    @Override
    protected void draw(GuiGraphics g, int mx, int my, float pt) {
        Ui.wrap(g, font, message, px + 12, py + 30, pw - 24, Ui.TEXT, 4);
    }
}
