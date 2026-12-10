package com.fantasyclasses.client.screen;

import com.fantasyclasses.client.ClientState;
import com.fantasyclasses.client.ui.FcButton;
import com.fantasyclasses.client.ui.FcScreen;
import com.fantasyclasses.client.ui.Ui;
import com.fantasyclasses.core.ClassType;
import com.fantasyclasses.core.Lang;
import com.fantasyclasses.net.Net;
import com.fantasyclasses.net.Packets;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

import java.util.List;
import java.util.UUID;

/** Player list menu for the party leader: pick an online player, press the confirm button to send the invite. */
public final class InviteSelectScreen extends FcScreen {
    private static final int ROW_H = 21;

    private UUID selected;
    private int page;
    private FcButton btnConfirm, btnPrev, btnNext, btnRefresh;
    private int listX, listY, listW, listH, perPage;
    private int ticks;
    private int refreshAt = -1;

    public InviteSelectScreen(Screen parent) {
        super(t("ui.invite.title"), parent);
        this.accent = Ui.BLUE;
    }

    @Override
    protected int wantW() { return 320; }

    @Override
    protected int wantH() { return 244; }

    @Override
    protected void build() {
        int pad = 10;
        listX = px + pad;
        listY = py + 42;
        listW = pw - pad * 2;
        int bottom = py + ph - 8;
        int bh = 20;
        listH = bottom - bh - 6 - listY - 18;
        perPage = Math.max(1, listH / ROW_H);
        int by = bottom - bh;
        btnConfirm = new FcButton(px + pad, by, listW - 78, bh, t("ui.invite.pick"), b -> doInvite());
        btnConfirm.primary(accent);
        btnConfirm.active = false;
        addRenderableWidget(btnConfirm);
        btnRefresh = new FcButton(px + pw - pad - 72, by, 72, bh, t("ui.invite.refresh"), b -> requestList());
        addRenderableWidget(btnRefresh);
        int pbY = listY + listH + 3;
        btnPrev = new FcButton(px + pad, pbY, 28, 14, "<", b -> {
            if (page > 0) page--;
        });
        btnNext = new FcButton(px + pad + 32, pbY, 28, 14, ">", b -> page++);
        addRenderableWidget(btnPrev);
        addRenderableWidget(btnNext);
        requestList();
    }

    private void requestList() {
        Net.toServer(new Packets.PartyAction(Packets.PartyAction.REQUEST_ONLINE, null, ""));
    }

    private List<Packets.OnlineEntry> entries() { return ClientState.online; }

    private Packets.OnlineEntry find(UUID id) {
        if (id == null) return null;
        for (Packets.OnlineEntry e : entries()) if (e.id.equals(id)) return e;
        return null;
    }

    private boolean invited(Packets.OnlineEntry e) {
        if ((e.flags & Packets.OnlineEntry.INVITED) != 0) return true;
        Packets.PartyState p = ClientState.party;
        if (p != null) for (Packets.SentInvite s : p.sent) if (s.target.equals(e.id)) return true;
        return false;
    }

    private boolean selectable(Packets.OnlineEntry e) {
        return e != null && (e.flags & Packets.OnlineEntry.IN_PARTY) == 0 && !invited(e);
    }

    private void doInvite() {
        Packets.OnlineEntry e = find(selected);
        if (!selectable(e)) return;
        Net.toServer(new Packets.PartyAction(Packets.PartyAction.INVITE, e.id, ""));
        refreshAt = ticks + 12;
    }

    @Override
    public void tick() {
        super.tick();
        ticks++;
        if (refreshAt >= 0 && ticks >= refreshAt) {
            refreshAt = -1;
            requestList();
        }
        if (ticks % 100 == 0) requestList();
        int pages = Math.max(1, (entries().size() + perPage - 1) / perPage);
        if (page >= pages) page = pages - 1;
        if (btnPrev != null) btnPrev.active = page > 0;
        if (btnNext != null) btnNext.active = page < pages - 1;
        Packets.OnlineEntry e = find(selected);
        if (btnConfirm != null) {
            boolean ok = selectable(e) && ClientState.isLeader();
            btnConfirm.active = ok;
            btnConfirm.setLabel(e == null ? t("ui.invite.pick") : t("ui.invite.confirm", e.name));
        }
    }

    @Override
    protected void draw(GuiGraphics g, int mx, int my, float pt) {
        Ui.text(g, font, t("ui.invite.list") + " (" + entries().size() + ")", listX, py + 28, Ui.GOLD);
        Ui.box(g, listX, listY, listW, listH, 0xFF141827, Ui.BORDER);
        List<Packets.OnlineEntry> list = entries();
        if (list.isEmpty()) {
            Ui.text(g, font, Ui.fit(font, t("ui.invite.empty"), listW - 12), listX + 8, listY + 8, Ui.FAINT);
        }
        int start = page * perPage;
        for (int i = 0; i < perPage; i++) {
            int idx = start + i;
            if (idx >= list.size()) break;
            Packets.OnlineEntry e = list.get(idx);
            int ry = listY + 2 + i * ROW_H;
            boolean can = selectable(e);
            boolean over = Ui.in(mx, my, listX + 2, ry, listW - 4, ROW_H - 2);
            ClassType c = ClassType.byId(e.classId);
            int ac = c == null ? Ui.FAINT : Ui.opaque(c.color);
            Ui.card(g, listX + 2, ry, listW - 4, ROW_H - 2, over && can, e.id.equals(selected), ac);
            int x = listX + 8;
            if (c != null) Ui.classIcon(g, c, x, ry + 2, 15);
            int ty = ry + (ROW_H - 2 - 8) / 2;
            int right = listX + listW - 8;
            String tag = (e.flags & Packets.OnlineEntry.IN_PARTY) != 0 ? t("ui.invite.in_party") : invited(e) ? t("ui.invite.invited") : "";
            if (!tag.isEmpty()) {
                Ui.right(g, font, tag, right, ty, Ui.FAINT);
                right -= font.width(tag) + 8;
            }
            String info = (c == null ? "" : t("class." + c.id + ".name") + "  ") + (e.level > 0 ? t("ui.level", e.level) : "");
            int infoW = Math.min(font.width(info), 110);
            Ui.right(g, font, Ui.fit(font, info, infoW), right, ty, Ui.DIM);
            right -= infoW + 8;
            Ui.text(g, font, Ui.fit(font, e.name, Math.max(20, right - (x + 19))), x + 19, ty, can ? Ui.TEXT : Ui.FAINT);
        }
        int pages = Math.max(1, (list.size() + perPage - 1) / perPage);
        Ui.text(g, font, (page + 1) + "/" + pages, listX + 66, listY + listH + 5, Ui.DIM);
        if (!ClientState.isLeader()) {
            Ui.text(g, font, Ui.fit(font, t("ui.party.leader_only"), listW - 80), listX + 100, listY + listH + 5, Ui.BAD);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        if (button != 0) return false;
        List<Packets.OnlineEntry> list = entries();
        int start = page * perPage;
        for (int i = 0; i < perPage; i++) {
            int idx = start + i;
            if (idx >= list.size()) break;
            int ry = listY + 2 + i * ROW_H;
            if (Ui.in(mx, my, listX + 2, ry, listW - 4, ROW_H - 2)) {
                Packets.OnlineEntry e = list.get(idx);
                selected = e.id.equals(selected) ? null : e.id;
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        int pages = Math.max(1, (entries().size() + perPage - 1) / perPage);
        if (delta < 0 && page < pages - 1) page++;
        else if (delta > 0 && page > 0) page--;
        return true;
    }

    @Override
    protected String titleText() { return Lang.t("ui.invite.title"); }
}
