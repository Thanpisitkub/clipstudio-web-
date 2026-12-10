package com.fantasyclasses.client;

import com.fantasyclasses.FantasyClasses;
import com.fantasyclasses.client.screen.ClassInfoScreen;
import com.fantasyclasses.client.screen.ClassSelectScreen;
import com.fantasyclasses.client.screen.InviteScreen;
import com.fantasyclasses.client.screen.PartyScreen;
import com.fantasyclasses.config.FcConfig;
import com.fantasyclasses.core.ClassType;
import com.fantasyclasses.core.Lang;
import com.fantasyclasses.core.SkillType;
import com.fantasyclasses.net.Net;
import com.fantasyclasses.net.Packets;
import com.fantasyclasses.server.Kits;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Client side Forge events: skill keys, window keys, invite pop-ups, log in / out and the kit tooltip. */
public final class ClientEvents {
    /** set by the packet handler when a new invite arrived and its window has not been shown yet */
    public static boolean invitePopupDue;
    private static final Set<UUID> POPUP_SHOWN = new HashSet<>();
    private static int errors;

    private ClientEvents() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (!mc.isPaused()) ClientState.tick++;
        if (mc.player == null || mc.level == null) return;
        try {
            if (mc.screen == null) {
                for (int i = 0; i < Keys.SKILL.length; i++) {
                    KeyMapping k = Keys.SKILL[i];
                    if (k == null) continue;
                    while (k.consumeClick()) cast(i);
                }
                while (Keys.CLASS_INFO != null && Keys.CLASS_INFO.consumeClick()) openInfo(mc);
                while (Keys.PARTY != null && Keys.PARTY.consumeClick()) openParty(mc);
            }
            if (invitePopupDue && mc.screen == null) showInvitePopup(mc);
        } catch (Throwable t) {
            if (errors++ < 3) FantasyClasses.LOGGER.error("Client tick failed", t);
        }
    }

    private static void cast(int slot) {
        ClassType c = ClientState.type();
        if (c != null && c.activeAt(slot) == null) return;
        // the server checks everything again (class, level, cooldown, rate limit)
        Net.toServer(new Packets.UseSkill(slot));
    }

    private static void openInfo(Minecraft mc) {
        if (ClientState.hasClass()) mc.setScreen(new ClassInfoScreen(null));
        else mc.setScreen(new ClassSelectScreen(null));
    }

    private static void openParty(Minecraft mc) {
        Net.toServer(new Packets.RequestSync());
        mc.setScreen(new PartyScreen(null));
    }

    private static void showInvitePopup(Minecraft mc) {
        invitePopupDue = false;
        for (int i = 0; i < ClientState.pendingInvites.size(); i++) {
            Packets.InviteInfo inv = ClientState.pendingInvites.get(i);
            if (POPUP_SHOWN.contains(inv.partyId)) continue;
            long at = ClientState.pendingInviteAt.get(i);
            if (ClientState.secondsLeft(inv.secondsLeft, at) <= 0) continue;
            POPUP_SHOWN.add(inv.partyId);
            mc.setScreen(new InviteScreen(inv, at, null));
            // more invites waiting: show them after this one is closed
            invitePopupDue = ClientState.pendingInvites.size() > i + 1;
            return;
        }
    }

    @SubscribeEvent
    public static void onLogin(ClientPlayerNetworkEvent.LoggingIn e) {
        ClientState.reset();
        POPUP_SHOWN.clear();
        invitePopupDue = false;
        Net.toServer(new Packets.RequestSync());
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut e) {
        ClientState.reset();
        POPUP_SHOWN.clear();
        invitePopupDue = false;
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent e) {
        try {
            ItemStack s = e.getItemStack();
            if (!Kits.isKitItem(s) || !FcConfig.CLIENT.showKitTooltip.get()) return;
            ClassType c = ClassType.byId(s.getTag().getString(Kits.TAG));
            if (c == null) return;
            e.getToolTip().add(Component.literal(Lang.t("tooltip.kit", Lang.t("class." + c.id + ".name"))).withStyle(ChatFormatting.GOLD));
            if (s.getTag().getBoolean(Kits.KATANA_TAG)) {
                e.getToolTip().add(Component.literal(Lang.t("tooltip.kit_katana")).withStyle(ChatFormatting.GRAY));
            }
        } catch (Throwable t) {
            // a tooltip must never break the game
        }
    }

    /** used by the skill-use unit of the screenshot tool */
    public static SkillType slotSkill(int slot) {
        ClassType c = ClientState.type();
        return c == null ? null : c.activeAt(slot);
    }
}
