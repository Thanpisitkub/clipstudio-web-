package com.fantasyclasses.client.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/** Flat button in the mod's style. Big hit area, clear hover / disabled states (works with a touch screen). */
public class FcButton extends AbstractWidget {
    public interface Press {
        void press(FcButton b);
    }

    private final Press press;
    public int accent = Ui.GOLD;
    /** primary buttons are filled with the accent colour */
    public boolean primary;
    public boolean danger;
    private String label;

    public FcButton(int x, int y, int w, int h, String label, Press press) {
        super(x, y, w, h, Component.literal(label));
        this.label = label;
        this.press = press;
    }

    public FcButton primary(int accent) {
        this.primary = true;
        this.accent = accent;
        return this;
    }

    public FcButton danger() {
        this.danger = true;
        return this;
    }

    public void setLabel(String s) {
        this.label = s;
        setMessage(Component.literal(s));
    }

    public String label() { return label; }

    @Override
    protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
        Font f = net.minecraft.client.Minecraft.getInstance().font;
        boolean hot = active && isHoveredOrFocused();
        int x = getX(), y = getY(), w = getWidth(), h = getHeight();
        int fill, border, text;
        if (!active) {
            fill = 0xFF1B2030;
            border = 0xFF2A3148;
            text = 0xFF5F6882;
        } else if (primary || danger) {
            int c = danger ? Ui.BAD : accent;
            fill = hot ? Ui.shade(c, 1.0F) : Ui.shade(c, 0.78F);
            border = hot ? 0xFFFFFFFF : Ui.shade(c, 1.15F);
            text = 0xFF101320;
        } else {
            fill = hot ? 0xFF3A4670 : 0xFF283050;
            border = hot ? accent : Ui.BORDER;
            text = Ui.TEXT;
        }
        Ui.box(g, x, y, w, h, fill, border);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, 0x22FFFFFF);
        String s = Ui.fit(f, label, w - 8);
        g.drawString(f, s, x + (w - f.width(s)) / 2, y + (h - f.lineHeight) / 2 + 1, text, false);
    }

    @Override
    public void onClick(double mx, double my) {
        if (active && press != null) press.press(this);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput out) {
        defaultButtonNarrationText(out);
    }
}
