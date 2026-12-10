package com.fantasyclasses.client.screen;

import com.fantasyclasses.client.ClientState;
import com.fantasyclasses.client.ui.FcButton;
import com.fantasyclasses.client.ui.FcScreen;
import com.fantasyclasses.client.ui.Ui;
import com.fantasyclasses.core.Lang;
import com.fantasyclasses.net.Net;
import com.fantasyclasses.net.Packets;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

import java.util.UUID;

/** The window an invited player sees: who invited, party size, time left, accept / decline. */
public final class InviteScreen extends FcScreen {
    private final Packets.InviteInfo info;
    private final long receivedMs;

    public InviteScreen(Packets.InviteInfo info, long receivedMs, Screen parent) {
        super(t("ui.invitepop.title"), parent);
        this.info = info;
        this.receivedMs = receivedMs;
        this.accent = Ui.GOOD;
    }

    public UUID partyId() { return info.partyId; }

    @Override
    protected int wantW() { return 280; }

    @Override
    protected int wantH() { return 122; }

    @Override
    protected void build() {
        int pad = 10;
        int bh = 20;
        int by = py + ph - 8 - bh;
        int bw = (pw - pad * 2 - 6) / 2;
        addRenderableWidget(new FcButton(px + pad, by, bw, bh, t("ui.party.accept"), b -> {
            Net.toServer(new Packets.PartyAction(Packets.PartyAction.ACCEPT, info.partyId, ""));
            ClientState.removeInvite(info.partyId);
            onClose();
        }).primary(Ui.GOOD));
        addRenderableWidget(new FcButton(px + pad + bw + 6, by, bw, bh, t("ui.party.decline"), b -> {
            Net.toServer(new Packets.PartyAction(Packets.PartyAction.DECLINE, info.partyId, ""));
            ClientState.removeInvite(info.partyId);
            onClose();
        }).danger());
        // "answer later" is the close button (X); invites stay available in the party window
    }

    @Override
    protected void draw(GuiGraphics g, int mx, int my, float pt) {
        Ui.wrap(g, font, t("ui.invitepop.text", info.inviterName, info.members, info.maxMembers), px + 12, py + 30, pw - 24, Ui.TEXT, 2);
        int left = ClientState.secondsLeft(info.secondsLeft, receivedMs);
        Ui.text(g, font, t("ui.party.expires", left), px + 12, py + 56, left <= 10 ? Ui.BAD : Ui.DIM);
        Ui.text(g, font, Ui.fit(font, t("ui.invitepop.later") + ": X", pw - 24), px + 12, py + 68, Ui.FAINT);
        if (left <= 0) onClose();
    }

    @Override
    protected String titleText() { return Lang.t("ui.invitepop.title"); }
}
