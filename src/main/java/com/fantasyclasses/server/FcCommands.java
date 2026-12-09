package com.fantasyclasses.server;

import com.fantasyclasses.core.ClassType;
import com.fantasyclasses.core.Lang;
import com.fantasyclasses.core.Leveling;
import com.fantasyclasses.data.PlayerClassData;
import com.fantasyclasses.net.Net;
import com.fantasyclasses.net.Packets;
import com.fantasyclasses.skill.SkillExec;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;
import java.util.Collection;

/** /fclass (operators) and /class (everybody). Party commands live in {@code PartyCommands}. */
public final class FcCommands {
    private static final SuggestionProvider<CommandSourceStack> CLASSES = (ctx, b) ->
            SharedSuggestionProvider.suggest(Arrays.stream(ClassType.values()).map(c -> c.id), b);

    private FcCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("fclass")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("set").then(Commands.argument("players", EntityArgument.players())
                        .then(Commands.argument("class", StringArgumentType.word()).suggests(CLASSES).executes(FcCommands::set))))
                .then(Commands.literal("level").then(Commands.argument("players", EntityArgument.players())
                        .then(Commands.argument("level", IntegerArgumentType.integer(1, Leveling.MAX_LEVEL)).executes(FcCommands::level))))
                .then(Commands.literal("exp").then(Commands.argument("players", EntityArgument.players())
                        .then(Commands.argument("amount", LongArgumentType.longArg(1L, 1_000_000L)).executes(FcCommands::exp))))
                .then(Commands.literal("reset").then(Commands.argument("players", EntityArgument.players()).executes(FcCommands::reset)))
                .then(Commands.literal("kit").then(Commands.argument("players", EntityArgument.players()).executes(FcCommands::kit)))
                .then(Commands.literal("use").then(Commands.argument("players", EntityArgument.players())
                        .then(Commands.argument("slot", IntegerArgumentType.integer(1, 6)).executes(FcCommands::use))))
                .then(Commands.literal("info")
                        .executes(c -> info(c, c.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(c -> info(c, EntityArgument.getPlayer(c, "player"))))));
        d.register(Commands.literal("class").executes(FcCommands::open));
    }

    // ------------------------------------------------------------------ feedback

    private static void say(CommandSourceStack src, String key, Object... args) {
        if (src.getEntity() instanceof ServerPlayer sp) {
            Msg.chat(sp, key, args);
        } else {
            String text = Lang.tr(Lang.TH, key, args);
            src.sendSuccess(() -> Component.literal(text), false);
        }
    }

    private static String name(ServerPlayer p) { return p.getGameProfile().getName(); }

    // ------------------------------------------------------------------ admin commands

    private static int set(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ClassType t = ClassType.byId(StringArgumentType.getString(c, "class"));
        if (t == null) {
            say(c.getSource(), "msg.cmd.unknown_class", StringArgumentType.getString(c, "class"));
            return 0;
        }
        Collection<ServerPlayer> ps = EntityArgument.getPlayers(c, "players");
        int n = 0;
        for (ServerPlayer p : ps) {
            if (ClassManager.choose(p, t, true)) {
                n++;
                say(c.getSource(), "msg.cmd.set", name(p), "@class." + t.id + ".name");
            }
        }
        return n;
    }

    private static int level(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        int lv = IntegerArgumentType.getInteger(c, "level");
        int n = 0;
        for (ServerPlayer p : EntityArgument.getPlayers(c, "players")) {
            if (!ClassManager.get(p).hasClass()) {
                say(c.getSource(), "msg.cmd.no_class", name(p));
                continue;
            }
            ClassManager.setLevel(p, lv);
            n++;
            say(c.getSource(), "msg.cmd.level", name(p), lv);
        }
        return n;
    }

    private static int exp(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        long amount = LongArgumentType.getLong(c, "amount");
        int n = 0;
        for (ServerPlayer p : EntityArgument.getPlayers(c, "players")) {
            if (!ClassManager.get(p).hasClass()) {
                say(c.getSource(), "msg.cmd.no_class", name(p));
                continue;
            }
            ClassManager.addExp(p, amount);
            n++;
            say(c.getSource(), "msg.cmd.exp", name(p), amount);
        }
        return n;
    }

    private static int reset(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        int n = 0;
        for (ServerPlayer p : EntityArgument.getPlayers(c, "players")) {
            ClassManager.reset(p);
            n++;
            say(c.getSource(), "msg.cmd.reset", name(p));
        }
        return n;
    }

    private static int kit(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        int n = 0;
        for (ServerPlayer p : EntityArgument.getPlayers(c, "players")) {
            ClassType t = ClassManager.type(p);
            if (t == null) {
                say(c.getSource(), "msg.cmd.no_class", name(p));
                continue;
            }
            Kits.give(p, t);
            n++;
            say(c.getSource(), "msg.cmd.kit", name(p));
        }
        return n;
    }

    private static int use(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        int slot = IntegerArgumentType.getInteger(c, "slot") - 1;
        int n = 0;
        for (ServerPlayer p : EntityArgument.getPlayers(c, "players")) {
            SkillExec.use(p, slot);
            n++;
        }
        return n;
    }

    private static int info(CommandContext<CommandSourceStack> c, ServerPlayer p) {
        PlayerClassData d = ClassManager.get(p);
        if (!d.hasClass()) {
            say(c.getSource(), "msg.cmd.no_class", name(p));
            return 0;
        }
        say(c.getSource(), "msg.cmd.info", name(p), "@class." + d.classId + ".name", d.level, d.exp, Leveling.expToNext(d.level));
        return 1;
    }

    // ------------------------------------------------------------------ /class

    private static int open(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        boolean has = ClassManager.get(p).hasClass();
        Net.toPlayer(p, new Packets.OpenScreen(has ? Packets.OpenScreen.CLASS_INFO : Packets.OpenScreen.CLASS_SELECT));
        return 1;
    }
}
