package com.fantasyclasses.client.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/** Wrapped text in a fixed area; when it is too long it gets "< 1/2 >" page buttons (no scrolling needed). */
public final class TextBox {
    private int page;
    private int pages = 1;
    private boolean pager;
    private int prevX, nextX, btnY;

    public void reset() { page = 0; }

    public void draw(GuiGraphics g, Font f, String text, int x, int y, int w, int h, int color) {
        List<FormattedCharSequence> lines = Ui.split(f, text, w);
        int lh = Ui.lineHeight(f);
        int visible = Math.max(1, h / lh);
        pager = lines.size() > visible;
        if (pager) visible = Math.max(1, (h - 14) / lh);
        pages = Math.max(1, (lines.size() + visible - 1) / visible);
        if (page >= pages) page = pages - 1;
        if (page < 0) page = 0;
        for (int i = 0; i < visible; i++) {
            int idx = page * visible + i;
            if (idx >= lines.size()) break;
            g.drawString(f, lines.get(idx), x, y + i * lh, color, false);
        }
        if (pager) {
            btnY = y + h - 12;
            nextX = x + w - 14;
            prevX = x + w - 50;
            Ui.center(g, f, (page + 1) + "/" + pages, x + w - 32, btnY + 2, Ui.DIM);
            Ui.box(g, prevX, btnY, 14, 12, page > 0 ? 0xFF283050 : 0xFF1B2030, Ui.BORDER);
            Ui.center(g, f, "<", prevX + 7, btnY + 2, page > 0 ? Ui.TEXT : Ui.FAINT);
            Ui.box(g, nextX, btnY, 14, 12, page < pages - 1 ? 0xFF283050 : 0xFF1B2030, Ui.BORDER);
            Ui.center(g, f, ">", nextX + 7, btnY + 2, page < pages - 1 ? Ui.TEXT : Ui.FAINT);
        }
    }

    public boolean click(double mx, double my) {
        if (!pager) return false;
        if (Ui.in(mx, my, prevX, btnY, 14, 12)) {
            if (page > 0) page--;
            return true;
        }
        if (Ui.in(mx, my, nextX, btnY, 14, 12)) {
            if (page < pages - 1) page++;
            return true;
        }
        return false;
    }

    public void scroll(double delta) {
        if (!pager) return;
        if (delta < 0 && page < pages - 1) page++;
        else if (delta > 0 && page > 0) page--;
    }
}
