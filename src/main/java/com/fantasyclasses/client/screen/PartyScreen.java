package com.fantasyclasses.client.screen;

import com.fantasyclasses.client.ClientState;
import com.fantasyclasses.client.Keys;
import com.fantasyclasses.client.ui.FcButton;
import com.fantasyclasses.client.ui.FcScreen;
import com.fantasyclasses.client.ui.Ui;
import com.fantasyclasses.core.ClassType;
import com.fantasyclasses.core.Lang;
import com.fantasyclasses.net.Net;
import com.fantasyclasses.net.Packets;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Party window: members with class, level, health and online state; buttons for invite / kick / change leader /
 * leave / disband (only the ones the player may use are enabled - the server checks again) and the party chat.
 */
public final class PartyScreen extends FcScreen {
    private UUID selected;
    private EditBox input;
    private String inputText = "";
    private String signature = "";
    private FcButton btnInvite, btnKick, btnTransfer, btnLeave, btnDisband, btnChat;

    private int listX, listY, listW, listH, sideX, sideW, chatY, chatH;
    private boolean requested;

    public PartyScreen(Screen parent) {
        super(t("ui.party.title"), parent);
        this.accent = Ui.BLUE;
    }

    @Override
    protected int wantW() { return 440; }

    @Override
    protected int wantH() { return 256; }

    private static String signatureOf() {
        Packets.PartyState p = ClientState.party;
        if (p == null) return "none";
        StringBuilder sb = new StringBuilder();
        sb.append(p.inParty).append(p.leader).append(p.chatMode).append(p.members.size()).append(p.invites.size()).append(p.sent.size());
        for (Packets.MemberInfo m : p.members) sb.append(m.id).append(m.online);
        return sb.toString();
    }

    @Override
    protected void build() {
        int pad = 10;
        listX = px + pad;
        listY = py + 30;
        sideW = Math.max(110, Math.min(150, pw * 34 / 100));
        listW = pw - pad * 2 - sideW - 10;
        sideX = listX + listW + 10;
        boolean in = ClientState.inParty();
        int bottom = py + ph - 8;
        int bh = 20;
        int gap = 4;
        signature = signatureOf();
        btnInvite = btnKick = btnTransfer = btnLeave = btnDisband = btnChat = null;
        input = null;

        if (!requested) {
            requested = true;
            Net.toServer(new Packets.RequestSync());
        }

        if (!in) {
            int y = listY + 70;
            addRenderableWidget(new FcButton(listX, y, Math.min(listW, 190), bh, t("ui.party.create"), b -> send(Packets.PartyAction.CREATE, null, "")).primary(accent));
            buildInviteAnswers(y + bh + 28);
            return;
        }

        Packets.PartyState p = ClientState.party;
        boolean leader = ClientState.isLeader();
        boolean full = p.members.size() >= p.maxSize;
        int y = listY;
        btnInvite = new FcButton(sideX, y, sideW, bh, t("ui.party.invite"), b -> minecraft.setScreen(new InviteSelectScreen(this)));
        btnInvite.primary(accent);
        btnInvite.active = leader && !full;
        addRenderableWidget(btnInvite);
        y += bh + gap;
        btnKick = new FcButton(sideX, y, sideW, bh, t("ui.party.kick"), b -> askKick());
        btnKick.active = leader && canPickTarget();
        addRenderableWidget(btnKick);
        y += bh + gap;
        btnTransfer = new FcButton(sideX, y, sideW, bh, t("ui.party.transfer"), b -> askTransfer());
        btnTransfer.active = leader && canPickTarget();
        addRenderableWidget(btnTransfer);
        y += bh + gap;
        btnLeave = new FcButton(sideX, y, sideW, bh, t("ui.party.leave"), b -> askLeave());
        addRenderableWidget(btnLeave);
        y += bh + gap;
        btnDisband = new FcButton(sideX, y, sideW, bh, t("ui.party.disband"), b -> askDisband()).danger();
        btnDisband.active = leader;
        addRenderableWidget(btnDisband);
        y += bh + gap;
        btnChat = new FcButton(sideX, y, sideW, bh, p.chatMode ? t("ui.party.chat_on") : t("ui.party.chat_off"),
                b -> send(Packets.PartyAction.CHAT_TOGGLE, null, ""));
        addRenderableWidget(btnChat);

        // chat input at the bottom of the left column
        int inputH = 18;
        int sendW = 44;
        input = new EditBox(font, listX, bottom - inputH, listW - sendW - 4, inputH, Component.literal(t("ui.party.chat_hint")));
        input.setMaxLength(200);
        input.setHint(Component.literal(t("ui.party.chat_hint")));
        input.setValue(inputText);
        input.setResponder(s -> inputText = s);
        addRenderableWidget(input);
        addRenderableWidget(new FcButton(listX + listW - sendW, bottom - inputH, sendW, inputH, t("ui.party.send"), b -> sendChat()).primary(accent));
        chatH = Math.max(24, Math.min(58, ph - 30 - 8 - inputH - 6 - 5 * 20 - 8));
        chatY = bottom - inputH - 4 - chatH;
        listH = chatY - 4 - listY;
    }

    private boolean canPickTarget() {
        return selected != null && !selected.equals(ClientState.myId()) && memberById(selected) != null;
    }

    private Packets.MemberInfo memberById(UUID id) {
        if (id == null || ClientState.party == null) return null;
        for (Packets.MemberInfo m : ClientState.party.members) if (m.id.equals(id)) return m;
        return null;
    }

    private void buildInviteAnswers(int startY) {
        Packets.PartyState p = ClientState.party;
        if (p == null) return;
        int max = Math.max(0, Math.min(p.invites.size(), (py + ph - 10 - startY) / 24));
        for (int i = 0; i < max; i++) {
            Packets.InviteInfo inv = p.invites.get(i);
            int y = startY + i * 24;
            int bw = 62;
            addRenderableWidget(new FcButton(listX + listW - bw * 2 - 4, y, bw, 18, t("ui.party.accept"), b -> send(Packets.PartyAction.ACCEPT, inv.partyId, "")).primary(Ui.GOOD));
            addRenderableWidget(new FcButton(listX + listW - bw, y, bw, 18, t("ui.party.decline"), b -> send(Packets.PartyAction.DECLINE, inv.partyId, "")));
        }
    }

    private void send(int action, UUID target, String text) {
        Net.toServer(new Packets.PartyAction(action, target, text));
    }

    private void sendChat() {
        String s = inputText == null ? "" : inputText.trim();
        if (s.isEmpty()) return;
        send(Packets.PartyAction.CHAT, null, s);
        inputText = "";
        if (input != null) input.setValue("");
    }

    private void askKick() {
        Packets.MemberInfo m = memberById(selected);
        if (m == null) return;
        UUID id = m.id;
        minecraft.setScreen(new ConfirmScreen(t("ui.party.kick"), t("ui.party.confirm_kick", m.name), accent, true, this,
                () -> send(Packets.PartyAction.KICK, id, "")));
    }

    private void askTransfer() {
        Packets.MemberInfo m = memberById(selected);
        if (m == null) return;
        UUID id = m.id;
        minecraft.setScreen(new ConfirmScreen(t("ui.party.transfer"), t("ui.party.confirm_transfer", m.name), accent, false, this,
                () -> send(Packets.PartyAction.TRANSFER, id, "")));
    }

    private void askLeave() {
        minecraft.setScreen(new ConfirmScreen(t("ui.party.leave"), t("ui.party.confirm_leave"), accent, true, this,
                () -> send(Packets.PartyAction.LEAVE, null, "")));
    }

    private void askDisband() {
        minecraft.setScreen(new ConfirmScreen(t("ui.party.disband"), t("ui.party.confirm_disband"), accent, true, this,
                () -> send(Packets.PartyAction.DISBAND, null, "")));
    }

    @Override
    public void tick() {
        super.tick();
        String now = signatureOf();
        if (!now.equals(signature)) {
            if (selected != null && memberById(selected) == null) selected = null;
            rebuildWidgets();
        }
    }

    // ------------------------------------------------------------------ drawing

    @Override
    protected void draw(GuiGraphics g, int mx, int my, float pt) {
        Packets.PartyState p = ClientState.party;
        if (!ClientState.inParty()) {
            drawNoParty(g, p);
            return;
        }
        drawMembers(g, p, mx, my);
        drawChat(g);
        Ui.text(g, font, Ui.fit(font, ClientState.isLeader() ? t("party.role.leader") : t("party.role.member"), sideW),
                sideX, py + ph - 8 - 12, Ui.FAINT);
        if (btnInvite != null && !btnInvite.active && btnInvite.isHovered()) {
            tooltip(ClientState.isLeader() ? t("ui.party.full_hint") : t("ui.party.leader_only"));
        } else if (btnKick != null && !btnKick.active && btnKick.isHovered()) {
            tooltip(ClientState.isLeader() ? t("ui.party.select_hint") : t("ui.party.leader_only"));
        } else if (btnTransfer != null && !btnTransfer.active && btnTransfer.isHovered()) {
            tooltip(ClientState.isLeader() ? t("ui.party.select_hint") : t("ui.party.leader_only"));
        } else if (btnDisband != null && !btnDisband.active && btnDisband.isHovered()) {
            tooltip(t("ui.party.leader_only"));
        }
    }

    private void drawNoParty(GuiGraphics g, Packets.PartyState p) {
        Ui.shadow(g, font, t("ui.party.no_party"), listX, listY + 4, Ui.TEXT);
        int max = p == null ? 5 : p.maxSize;
        Ui.wrap(g, font, t("ui.party.no_party_help", max), listX, listY + 20, listW, Ui.DIM, 3);
        int y = listY + 70 + 20 + 8;
        Ui.text(g, font, t("ui.party.pending"), listX, y, Ui.GOLD);
        y += 12;
        if (p == null || p.invites.isEmpty()) {
            Ui.text(g, font, t("ui.party.no_invites"), listX, y + 2, Ui.FAINT);
            return;
        }
        int max2 = Math.max(0, Math.min(p.invites.size(), (py + ph - 10 - y) / 24));
        for (int i = 0; i < max2; i++) {
            Packets.InviteInfo inv = p.invites.get(i);
            int yy = y + i * 24;
            int left = ClientState.secondsLeft(inv.secondsLeft, ClientState.partyAtMs);
            Ui.text(g, font, Ui.fit(font, t("ui.party.from", inv.inviterName, inv.members, inv.maxMembers), listW - 140), listX, yy, Ui.TEXT);
            Ui.small(g, font, t("ui.party.expires", left), listX, yy + 10, 0.75F, Ui.DIM);
        }
        // side panel: short explanation of the keys
        Ui.wrap(g, font, "[" + Keys.label(Keys.PARTY) + "]  " + t("ui.party.title"), sideX, listY + 4, sideW, Ui.FAINT, 2);
    }

    private void drawMembers(GuiGraphics g, Packets.PartyState p, int mx, int my) {
        Ui.box(g, listX, listY, listW, listH, 0xFF141827, Ui.BORDER);
        Ui.text(g, font, t("ui.party.members", p.members.size(), p.maxSize), listX + 6, listY + 5, Ui.GOLD);
        int hy = listY + 18;
        int avail = listY + listH - hy - 2;
        int rows = Math.max(1, p.members.size() + Math.min(p.sent.size(), 2));
        int rowH = Math.max(15, Math.min(24, avail / Math.max(1, rows)));
        int maxRows = Math.max(1, avail / rowH);
        int shown = 0;
        UUID me = ClientState.myId();
        for (Packets.MemberInfo m : p.members) {
            if (shown >= maxRows - (p.members.size() > maxRows ? 1 : 0)) break;
            int ry = hy + shown * rowH;
            boolean over = Ui.in(mx, my, listX + 3, ry, listW - 6, rowH - 2);
            boolean isSel = m.id.equals(selected);
            ClassType c = ClassType.byId(m.classId);
            int ac = c == null ? Ui.FAINT : Ui.opaque(c.color);
            Ui.card(g, listX + 3, ry, listW - 6, rowH - 2, over, isSel, ac);
            int x = listX + 9;
            int tx = x;
            if (c != null && rowH >= 18) {
                Ui.classIcon(g, c, x, ry + (rowH - 2 - 14) / 2, 14);
                tx = x + 18;
            }
            boolean leader = m.id.equals(p.leader);
            int ty = ry + (rowH - 2 - 8) / 2;
            String name = (leader ? "* " : "") + m.name + (m.id.equals(me) ? " " + t("ui.party.you") : "");
            int right = listX + listW - 10;
            // status dot
            g.fill(right - 5, ty + 1, right, ty + 6, m.online ? 0xFF62D391 : 0xFF6B7080);
            right -= 11;
            // health bar
            int barW = 34;
            if (m.online) {
                double frac = m.maxHp <= 0 ? 0 : Math.max(0, Math.min(1, m.hp / m.maxHp));
                int bc = frac > 0.5 ? Ui.GOOD : frac > 0.25 ? Ui.GOLD : Ui.BAD;
                Ui.bar(g, right - barW, ty + 1, barW, 5, frac, bc);
                right -= barW + 5;
            }
            String lv = m.level > 0 ? t("ui.level", m.level) : "";
            if (!lv.isEmpty()) {
                Ui.right(g, font, lv, right, ty, Ui.DIM);
                right -= font.width(lv) + 6;
            }
            Ui.text(g, font, Ui.fit(font, name, Math.max(20, right - tx)), tx, ty, m.online ? (leader ? Ui.GOLD : Ui.TEXT) : Ui.FAINT);
            shown++;
        }
        if (shown < p.members.size()) {
            int ry = hy + shown * rowH;
            Ui.text(g, font, t("ui.party.more", p.members.size() - shown), listX + 8, ry + 2, Ui.FAINT);
            shown++;
        }
        int sy = hy + shown * rowH;
        int idx = 0;
        for (Packets.SentInvite s : p.sent) {
            if (idx >= 2 || sy + 10 > listY + listH - 2) break;
            int left = ClientState.secondsLeft(s.secondsLeft, ClientState.partyAtMs);
            Ui.text(g, font, Ui.fit(font, s.name + " - " + t("ui.party.waiting") + " (" + left + "s)", listW - 14), listX + 8, sy, Ui.FAINT);
            sy += 11;
            idx++;
        }
    }

    private void drawChat(GuiGraphics g) {
        Ui.box(g, listX, chatY, listW, chatH, 0xFF10131F, Ui.BORDER);
        List<FormattedCharSequence> lines = new ArrayList<>();
        for (String l : ClientState.partyLog) lines.addAll(Ui.split(font, l, listW - 10));
        int lh = Ui.lineHeight(font);
        int vis = Math.max(1, (chatH - 4) / lh);
        int start = Math.max(0, lines.size() - vis);
        int y = chatY + 3;
        for (int i = start; i < lines.size(); i++) {
            g.drawString(font, lines.get(i), listX + 5, y, 0xFFBFE3FF, false);
            y += lh;
        }
        if (lines.isEmpty()) Ui.text(g, font, Ui.fit(font, t("ui.party.chat_hint"), listW - 10), listX + 5, chatY + 3, Ui.FAINT);
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        if (button != 0 || !ClientState.inParty()) return false;
        Packets.PartyState p = ClientState.party;
        int hy = listY + 18;
        int avail = listY + listH - hy - 2;
        int rows = Math.max(1, p.members.size() + Math.min(p.sent.size(), 2));
        int rowH = Math.max(15, Math.min(24, avail / Math.max(1, rows)));
        int maxRows = Math.max(1, avail / rowH);
        int shown = 0;
        for (Packets.MemberInfo m : p.members) {
            if (shown >= maxRows - (p.members.size() > maxRows ? 1 : 0)) break;
            int ry = hy + shown * rowH;
            if (Ui.in(mx, my, listX + 3, ry, listW - 6, rowH - 2)) {
                selected = m.id.equals(selected) ? null : m.id;
                rebuildWidgets();
                return true;
            }
            shown++;
        }
        return false;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (input != null && input.isFocused()) {
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                sendChat();
                return true;
            }
            return super.keyPressed(key, scan, mods);
        }
        if (Keys.PARTY != null && Keys.PARTY.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    protected String titleText() { return Lang.t("ui.party.title"); }
}
