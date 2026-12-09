package com.fantasyclasses.party;

import com.fantasyclasses.net.Net;
import com.fantasyclasses.net.Packets;
import com.fantasyclasses.server.Msg;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/**
 * /party ... and /p &lt;message&gt;. Everybody may use them; the permission rules (leader only actions, membership) are
 * checked in {@link PartyService#handle}, the same place the buttons of the window end up in.
 */
public final class PartyCommands {
    private static final SuggestionProvider<CommandSourceStack> MEMBERS = (ctx, b) -> {
        if (ctx.getSource().getEntity() instanceof ServerPlayer p) return SharedSuggestionProvider.suggest(PartyService.memberNames(p), b);
        return b.buildFuture();
    };

    private PartyCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        LiteralArgumentBuilder<CommandSourceStack> party = Commands.literal("party")
                .executes(c -> openWindow(c))
                .then(Commands.literal("create").executes(c -> simple(c, Packets.PartyAction.CREATE)))
                .then(Commands.literal("invite").then(Commands.argument("player", EntityArgument.player()).executes(PartyCommands::invite)))
                .then(Commands.literal("accept").executes(c -> answer(c, null, true))
                        .then(Commands.argument("from", StringArgumentType.word()).executes(c -> answer(c, StringArgumentType.getString(c, "from"), true))))
                .then(Commands.literal("decline").executes(c -> answer(c, null, false))
                        .then(Commands.argument("from", StringArgumentType.word()).executes(c -> answer(c, StringArgumentType.getString(c, "from"), false))))
                .then(Commands.literal("kick").then(Commands.argument("member", StringArgumentType.word()).suggests(MEMBERS)
                        .executes(c -> member(c, Packets.PartyAction.KICK))))
                .then(Commands.literal("leader").then(Commands.argument("member", StringArgumentType.word()).suggests(MEMBERS)
                        .executes(c -> member(c, Packets.PartyAction.TRANSFER))))
                .then(Commands.literal("leave").executes(c -> simple(c, Packets.PartyAction.LEAVE)))
                .then(Commands.literal("disband").executes(c -> simple(c, Packets.PartyAction.DISBAND)))
                .then(Commands.literal("list").executes(PartyCommands::list))
                .then(Commands.literal("chat").executes(c -> simple(c, Packets.PartyAction.CHAT_TOGGLE))
                        .then(Commands.argument("message", StringArgumentType.greedyString()).executes(PartyCommands::say)));
        d.register(party);
        d.register(Commands.literal("p").then(Commands.argument("message", StringArgumentType.greedyString()).executes(PartyCommands::say)));
    }

    private static int openWindow(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        PartyService.sendState(p);
        Net.toPlayer(p, new Packets.OpenScreen(Packets.OpenScreen.PARTY));
        return 1;
    }

    private static int simple(CommandContext<CommandSourceStack> c, int action) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        PartyService.handle(p, action, null, "");
        return 1;
    }

    private static int invite(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        ServerPlayer t = EntityArgument.getPlayer(c, "player");
        PartyService.handle(p, Packets.PartyAction.INVITE, t.getUUID(), "");
        return 1;
    }

    private static int answer(CommandContext<CommandSourceStack> c, String from, boolean accept) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        UUID partyId = PartyService.findInvite(p, from);
        if (partyId == null) {
            Msg.chat(p, PartyService.inviteCount(p) > 1 ? "party.err.which_invite" : "party.err.no_invite");
            return 0;
        }
        PartyService.handle(p, accept ? Packets.PartyAction.ACCEPT : Packets.PartyAction.DECLINE, partyId, "");
        return 1;
    }

    private static int member(CommandContext<CommandSourceStack> c, int action) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        String name = StringArgumentType.getString(c, "member");
        UUID target = PartyService.findMember(p, name);
        if (target == null) {
            Msg.chat(p, "party.err.not_member");
            return 0;
        }
        PartyService.handle(p, action, target, "");
        return 1;
    }

    private static int list(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        PartyService.list(c.getSource().getPlayerOrException());
        return 1;
    }

    private static int say(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        PartyService.handle(p, Packets.PartyAction.CHAT, null, StringArgumentType.getString(c, "message"));
        return 1;
    }
}
