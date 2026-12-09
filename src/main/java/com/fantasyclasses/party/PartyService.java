package com.fantasyclasses.party;

import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** (temporary - the real service replaces this file when the party glue is written) */
public final class PartyService {
    private PartyService() {}

    public static void sendState(ServerPlayer p) {}

    public static void handle(ServerPlayer p, int action, UUID target, String text) {}

    public static boolean sameParty(UUID a, UUID b) { return false; }

    /** online members of the player's party, including the player; just the player when there is no party */
    public static List<ServerPlayer> onlineMembers(ServerPlayer p) {
        List<ServerPlayer> l = new ArrayList<>();
        l.add(p);
        return l;
    }
}
