package com.fantasyclasses.server;

import com.fantasyclasses.net.Net;
import com.fantasyclasses.net.Packets;
import net.minecraft.server.level.ServerPlayer;

/**
 * Sends a translated message to a player: the server only sends the key + arguments and every client
 * translates it with its own language setting (Thai / English). Arguments starting with "@" are keys too.
 */
public final class Msg {
    private Msg() {}

    public static void chat(ServerPlayer p, String key, Object... args) { send(p, Packets.Message.CHAT, key, args); }

    public static void action(ServerPlayer p, String key, Object... args) { send(p, Packets.Message.ACTION, key, args); }

    public static void both(ServerPlayer p, String key, Object... args) { send(p, Packets.Message.BOTH, key, args); }

    public static void send(ServerPlayer p, int type, String key, Object... args) {
        if (p == null) return;
        String[] a = new String[args == null ? 0 : args.length];
        for (int i = 0; i < a.length; i++) a[i] = String.valueOf(args[i]);
        Net.toPlayer(p, new Packets.Message(type, key, a));
    }

    /** number formatting helper (one decimal, dot separator) */
    public static String num(double v) {
        if (Math.abs(v - Math.rint(v)) < 0.05) return Long.toString(Math.round(v));
        return String.format(java.util.Locale.ROOT, "%.1f", v);
    }
}
