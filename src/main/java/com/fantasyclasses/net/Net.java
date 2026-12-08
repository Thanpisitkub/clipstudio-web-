package com.fantasyclasses.net;

import com.fantasyclasses.FantasyClasses;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** The mod's network channel. */
public final class Net {
    public static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(FantasyClasses.MODID, "main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private static boolean registered;

    private Net() {}

    public static synchronized void register() {
        if (registered) return;
        registered = true;
        int id = 0;
        CHANNEL.messageBuilder(Packets.ChooseClass.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(Packets.ChooseClass::encode).decoder(Packets.ChooseClass::decode).consumerMainThread(Packets.ChooseClass::handle).add();
        CHANNEL.messageBuilder(Packets.UseSkill.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(Packets.UseSkill::encode).decoder(Packets.UseSkill::decode).consumerMainThread(Packets.UseSkill::handle).add();
        CHANNEL.messageBuilder(Packets.RequestSync.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(Packets.RequestSync::encode).decoder(Packets.RequestSync::decode).consumerMainThread(Packets.RequestSync::handle).add();
        CHANNEL.messageBuilder(Packets.PartyAction.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(Packets.PartyAction::encode).decoder(Packets.PartyAction::decode).consumerMainThread(Packets.PartyAction::handle).add();

        CHANNEL.messageBuilder(Packets.SyncClass.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Packets.SyncClass::encode).decoder(Packets.SyncClass::decode).consumerMainThread(Packets.SyncClass::handle).add();
        CHANNEL.messageBuilder(Packets.Cooldown.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Packets.Cooldown::encode).decoder(Packets.Cooldown::decode).consumerMainThread(Packets.Cooldown::handle).add();
        CHANNEL.messageBuilder(Packets.Message.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Packets.Message::encode).decoder(Packets.Message::decode).consumerMainThread(Packets.Message::handle).add();
        CHANNEL.messageBuilder(Packets.OpenScreen.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Packets.OpenScreen::encode).decoder(Packets.OpenScreen::decode).consumerMainThread(Packets.OpenScreen::handle).add();
        CHANNEL.messageBuilder(Packets.PartyState.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Packets.PartyState::encode).decoder(Packets.PartyState::decode).consumerMainThread(Packets.PartyState::handle).add();
        CHANNEL.messageBuilder(Packets.PartyInvite.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Packets.PartyInvite::encode).decoder(Packets.PartyInvite::decode).consumerMainThread(Packets.PartyInvite::handle).add();
        CHANNEL.messageBuilder(Packets.PartyChat.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Packets.PartyChat::encode).decoder(Packets.PartyChat::decode).consumerMainThread(Packets.PartyChat::handle).add();
        CHANNEL.messageBuilder(Packets.OnlinePlayers.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Packets.OnlinePlayers::encode).decoder(Packets.OnlinePlayers::decode).consumerMainThread(Packets.OnlinePlayers::handle).add();
    }

    /** never throws: a failed send must not break gameplay logic */
    public static void toPlayer(ServerPlayer player, Object msg) {
        try {
            if (player == null || player.connection == null) return;
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), msg);
        } catch (Throwable t) {
            FantasyClasses.LOGGER.warn("Could not send {} to {}: {}", msg.getClass().getSimpleName(), player == null ? "?" : player.getGameProfile().getName(), t.toString());
        }
    }

    public static void toServer(Object msg) {
        try {
            CHANNEL.sendToServer(msg);
        } catch (Throwable t) {
            FantasyClasses.LOGGER.warn("Could not send {} to the server: {}", msg.getClass().getSimpleName(), t.toString());
        }
    }
}
