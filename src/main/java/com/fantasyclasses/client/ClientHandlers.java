package com.fantasyclasses.client;

import com.fantasyclasses.FantasyClasses;
import com.fantasyclasses.client.screen.ClassInfoScreen;
import com.fantasyclasses.client.screen.ClassSelectScreen;
import com.fantasyclasses.client.screen.InviteScreen;
import com.fantasyclasses.client.screen.PartyScreen;
import com.fantasyclasses.core.ClassType;
import com.fantasyclasses.core.Lang;
import com.fantasyclasses.core.SkillType;
import com.fantasyclasses.net.Packets;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Receives the server -> client messages (already on the client main thread). */
public final class ClientHandlers {
    private ClientHandlers() {}

    public static void onSync(Packets.SyncClass m) {
        ClientState.classId = m.classId;
        ClientState.level = m.level;
        ClientState.exp = m.exp;
        ClientState.expNeed = m.expNeed;
        ClientState.unlockAll = m.unlockAll;
        ClientState.synced = true;
        float[] st = new float[6];
        for (int i = 0; i < st.length && i < m.stats.length; i++) st[i] = m.stats[i];
        ClientState.stats = st;
        ClassType c = ClientState.type();
        for (int i = 0; i < 6; i++) {
            int left = i < m.cooldownTicks.length ? m.cooldownTicks[i] : 0;
            SkillType s = c == null ? null : c.activeAt(i);
            if (left > 0 && s != null) ClientState.setCooldown(i, left, ClientState.expectedCooldown(s));
            else if (left <= 0) {
                ClientState.cdEnd[i] = 0;
                ClientState.cdTotal[i] = 0;
            }
        }
    }

    public static void onCooldown(Packets.Cooldown m) {
        ClassType c = ClientState.type();
        SkillType s = c == null ? null : c.activeAt(m.slot);
        int total = s == null ? m.ticks : ClientState.expectedCooldown(s);
        ClientState.setCooldown(m.slot, m.ticks, total);
    }

    public static void onMessage(Packets.Message m) {
        Minecraft mc = Minecraft.getInstance();
        Object[] args = new Object[m.args.length];
        for (int i = 0; i < args.length; i++) {
            String a = m.args[i];
            // "#some.vanilla.key" = translate with the game's own language (item and mob names)
            args[i] = a.length() > 1 && a.charAt(0) == '#' ? I18n.get(a.substring(1)) : a;
        }
        String text = Lang.t(m.key, args);
        Component c = Component.literal(text).withStyle(colorFor(m.key));
        if ((m.type == Packets.Message.CHAT || m.type == Packets.Message.BOTH) && mc.gui != null) {
            mc.gui.getChat().addMessage(c);
        }
        if ((m.type == Packets.Message.ACTION || m.type == Packets.Message.BOTH) && mc.gui != null) {
            mc.gui.setOverlayMessage(c, false);
        }
    }

    private static ChatFormatting colorFor(String key) {
        if (key.startsWith("party.err") || key.equals("msg.skill.cooldown") || key.equals("msg.skill.locked")
                || key.equals("msg.skill.no_class") || key.equals("msg.cmd.no_class")) return ChatFormatting.RED;
        if (key.equals("msg.level.up") || key.equals("msg.skill.unlocked") || key.equals("msg.class.chosen")
                || key.equals("msg.level.max")) return ChatFormatting.GOLD;
        if (key.startsWith("party.")) return ChatFormatting.AQUA;
        if (key.startsWith("msg.heal") || key.startsWith("msg.blessing") || key.startsWith("msg.purify")) return ChatFormatting.GREEN;
        return ChatFormatting.YELLOW;
    }

    public static void onOpenScreen(Packets.OpenScreen m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        try {
            switch (m.screen) {
                case Packets.OpenScreen.CLASS_SELECT:
                    if (mc.screen instanceof ClassSelectScreen) return;
                    if (ClientState.hasClass() || mc.screen instanceof DeathScreen) return;
                    mc.setScreen(new ClassSelectScreen(null));
                    break;
                case Packets.OpenScreen.CLASS_INFO:
                    if (mc.screen instanceof ClassInfoScreen) return;
                    mc.setScreen(new ClassInfoScreen(null));
                    break;
                case Packets.OpenScreen.PARTY:
                    if (mc.screen instanceof PartyScreen) return;
                    mc.setScreen(new PartyScreen(null));
                    break;
                default:
                    break;
            }
        } catch (Throwable t) {
            FantasyClasses.LOGGER.error("Could not open screen {}", m.screen, t);
        }
    }

    public static void onPartyState(Packets.PartyState m) {
        ClientState.party = m;
        ClientState.partyAtMs = System.currentTimeMillis();
        // forget invites that are no longer listed (answered / expired)
        Set<UUID> ids = new HashSet<>();
        for (Packets.InviteInfo i : m.invites) ids.add(i.partyId);
        for (int i = ClientState.pendingInvites.size() - 1; i >= 0; i--) {
            if (!ids.contains(ClientState.pendingInvites.get(i).partyId)) {
                ClientState.pendingInvites.remove(i);
                ClientState.pendingInviteAt.remove(i);
            }
        }
    }

    public static void onPartyInvite(Packets.PartyInvite m) {
        if (m.gone) {
            ClientState.removeInvite(m.info.partyId);
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof InviteScreen is && is.partyId().equals(m.info.partyId)) is.onClose();
            return;
        }
        ClientState.removeInvite(m.info.partyId);
        ClientState.pendingInvites.add(m.info);
        ClientState.pendingInviteAt.add(System.currentTimeMillis());
        ClientEvents.invitePopupDue = true;
    }

    public static void onPartyChat(Packets.PartyChat m) {
        Minecraft mc = Minecraft.getInstance();
        String line = m.sender + ": " + m.text;
        ClientState.addPartyLog(line);
        if (mc.gui != null) {
            mc.gui.getChat().addMessage(Component.literal(Lang.t("party.chat.prefix") + " " + line).withStyle(ChatFormatting.AQUA));
        }
    }

    public static void onOnlinePlayers(Packets.OnlinePlayers m) {
        ClientState.online = m.entries;
        ClientState.onlineAtMs = System.currentTimeMillis();
    }
}
