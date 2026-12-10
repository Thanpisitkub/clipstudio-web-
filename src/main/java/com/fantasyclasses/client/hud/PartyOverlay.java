package com.fantasyclasses.client.hud;

import com.fantasyclasses.FantasyClasses;
import com.fantasyclasses.client.ClientState;
import com.fantasyclasses.client.ui.Ui;
import com.fantasyclasses.config.FcConfig;
import com.fantasyclasses.core.ClassType;
import com.fantasyclasses.net.Packets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/** Small party list on the screen: name, class colour, health bar, leader star, offline marker. */
public final class PartyOverlay implements IGuiOverlay {
    private static int errors;

    @Override
    public void render(ForgeGui gui, GuiGraphics g, float partialTick, int sw, int sh) {
        if (errors > 5) return;
        try {
            draw(g);
        } catch (Throwable t) {
            if (errors++ < 3) FantasyClasses.LOGGER.error("Party list failed to draw", t);
        }
    }

    private static void draw(GuiGraphics g) {
        if (!FcConfig.CLIENT.partyHudEnabled.get()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        Packets.PartyState p = ClientState.party;
        if (p == null || !p.inParty || p.members.isEmpty()) return;
        Font f = mc.font;
        int x = FcConfig.CLIENT.partyHudX.get();
        int y = FcConfig.CLIENT.partyHudY.get();
        int w = 92;
        int rowH = 17;
        g.fill(x - 2, y - 2, x + w + 2, y + 10 + p.members.size() * rowH, 0x70000000);
        Ui.small(g, f, ClientState.t("ui.party.members", p.members.size(), p.maxSize), x, y, 0.75F, 0xFFE9BE55);
        int yy = y + 10;
        for (Packets.MemberInfo m : p.members) {
            ClassType c = ClassType.byId(m.classId);
            int accent = c == null ? Ui.FAINT : Ui.opaque(c.color);
            g.fill(x, yy, x + 2, yy + rowH - 3, m.online ? accent : 0xFF55596A);
            boolean leader = m.id.equals(p.leader);
            String name = (leader ? "* " : "") + m.name;
            int color = m.online ? 0xFFFFFFFF : 0xFF8A8FA0;
            Ui.text(g, f, Ui.fit(f, name, w - 6), x + 5, yy, color);
            double frac = m.maxHp <= 0 ? 0.0 : Math.max(0.0, Math.min(1.0, m.hp / m.maxHp));
            int bar = frac > 0.5 ? 0xFF62D391 : frac > 0.25 ? 0xFFE9BE55 : 0xFFEB6A72;
            if (!m.online) {
                Ui.small(g, f, ClientState.t("party.status.offline"), x + 5, yy + 10, 0.6F, 0xFF8A8FA0);
            } else {
                Ui.bar(g, x + 5, yy + 10, w - 6, 3, frac, bar);
            }
            yy += rowH;
        }
    }
}
