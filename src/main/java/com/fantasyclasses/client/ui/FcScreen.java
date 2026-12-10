package com.fantasyclasses.client.ui;

import com.fantasyclasses.FantasyClasses;
import com.fantasyclasses.client.ClientState;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Base of every window: a centred panel that shrinks to fit small (phone) screens, a title line, a close
 * button that is always visible, and a safety net so a drawing error never crashes the game.
 */
public abstract class FcScreen extends Screen {
    protected final Screen parent;
    protected int px, py, pw, ph;
    protected int accent = Ui.GOLD;
    /** pauses the game in single player while the window is open */
    protected boolean pauses;
    protected boolean dimBackground = true;
    /** false = no close button and no ESC (forced class selection) */
    protected boolean closable = true;
    protected FcButton closeButton;
    private int drawErrors;
    private final List<List<Component>> pendingTooltips = new ArrayList<>();

    protected FcScreen(String title, Screen parent) {
        super(Component.literal(title));
        this.parent = parent;
    }

    protected abstract int wantW();

    protected abstract int wantH();

    /** create the widgets; px/py/pw/ph are already set */
    protected abstract void build();

    /** draw the content (before the widgets are drawn on top) */
    protected abstract void draw(GuiGraphics g, int mx, int my, float pt);

    protected String titleText() { return getTitle().getString(); }

    protected void computePanel() {
        pw = Math.max(120, Math.min(wantW(), width - 6));
        ph = Math.max(100, Math.min(wantH(), height - 6));
        px = (width - pw) / 2;
        py = (height - ph) / 2;
    }

    @Override
    protected void init() {
        computePanel();
        pendingTooltips.clear();
        try {
            build();
        } catch (Throwable t) {
            FantasyClasses.LOGGER.error("Could not build the window {}", getClass().getSimpleName(), t);
            onClose();
            return;
        }
        if (closable) {
            closeButton = new FcButton(px + pw - 22, py + 6, 16, 16, "X", b -> onClose());
            closeButton.danger();
            addRenderableWidget(closeButton);
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        if (dimBackground) g.fill(0, 0, width, height, Ui.DIM_BG);
        Ui.panel(g, px, py, pw, ph, accent);
        String title = titleText();
        if (title != null && !title.isEmpty()) {
            Ui.shadow(g, font, Ui.fit(font, title, pw - 40), px + 10, py + 9, Ui.TEXT);
        }
        try {
            draw(g, mx, my, pt);
        } catch (Throwable t) {
            if (drawErrors++ < 3) FantasyClasses.LOGGER.error("Window {} failed while drawing", getClass().getSimpleName(), t);
            if (drawErrors > 8) {
                onClose();
                return;
            }
        }
        super.render(g, mx, my, pt);
        try {
            drawTop(g, mx, my, pt);
        } catch (Throwable t) {
            if (drawErrors++ < 3) FantasyClasses.LOGGER.error("Window {} failed while drawing", getClass().getSimpleName(), t);
        }
        for (List<Component> tip : pendingTooltips) g.renderTooltip(font, tip, java.util.Optional.empty(), mx, my);
        pendingTooltips.clear();
    }

    /** drawn after the widgets (pop-ups, overlays) */
    protected void drawTop(GuiGraphics g, int mx, int my, float pt) {}

    /** tooltip drawn at the very end of the frame, on top of everything */
    protected void tooltip(List<Component> lines) { pendingTooltips.add(lines); }

    protected void tooltip(String line) {
        List<Component> l = new ArrayList<>();
        for (String s : line.split("\n")) l.add(Component.literal(s));
        pendingTooltips.add(l);
    }

    @Override
    public boolean isPauseScreen() { return pauses; }

    @Override
    public boolean shouldCloseOnEsc() { return closable; }

    @Override
    public void onClose() {
        if (minecraft != null) minecraft.setScreen(parent);
    }

    protected static String t(String key, Object... args) { return ClientState.t(key, args); }
}
