package ru.hugmod;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

/** /hug <игрок> | /hug toggle | /hug stats | /hug reload  (алиас: /obnyat) */
public final class HugCommand {
    private HugCommand() {}

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        LiteralArgumentBuilder<ServerCommandSource> root = CommandManager.literal("hug")
                .executes(HugCommand::usage)
                .then(CommandManager.literal("toggle").executes(HugCommand::toggle))
                .then(CommandManager.literal("stats").executes(HugCommand::stats))
                .then(CommandManager.literal("reload")
                        .requires(src -> src.hasPermissionLevel(2))
                        .executes(HugCommand::reload))
                .then(CommandManager.argument("player", EntityArgumentType.player())
                        .executes(HugCommand::hug));

        LiteralCommandNode<ServerCommandSource> node = dispatcher.register(root);
        dispatcher.register(CommandManager.literal("obnyat").executes(HugCommand::usage).redirect(node));
    }

    private static void reply(ServerCommandSource src, String text) {
        Text t = ColorText.parse(text);
        src.sendFeedback(() -> t, false);
    }

    private static int usage(CommandContext<ServerCommandSource> ctx) {
        reply(ctx.getSource(), HugMod.config().msg("usage"));
        return 1;
    }

    private static int reload(CommandContext<ServerCommandSource> ctx) {
        HugMod.reloadConfig();
        reply(ctx.getSource(), HugMod.config().msg("reloaded"));
        return 1;
    }

    private static int toggle(CommandContext<ServerCommandSource> ctx) {
        ServerPlayerEntity p = ctx.getSource().getPlayer();
        if (p == null) {
            reply(ctx.getSource(), HugMod.config().msg("players-only"));
            return 0;
        }
        boolean enabled = HugMod.data().toggle(p.getUuid());
        reply(ctx.getSource(), HugMod.config().msg(enabled ? "toggle-on" : "toggle-off"));
        return 1;
    }

    private static int stats(CommandContext<ServerCommandSource> ctx) {
        ServerPlayerEntity p = ctx.getSource().getPlayer();
        if (p == null) {
            reply(ctx.getSource(), HugMod.config().msg("players-only"));
            return 0;
        }
        HugData.Stats s = HugMod.data().statsOf(p.getUuid());
        reply(ctx.getSource(), HugMod.config().msg("stats")
                .replace("%given%", String.valueOf(s.given))
                .replace("%received%", String.valueOf(s.received)));
        return 1;
    }

    private static int hug(CommandContext<ServerCommandSource> ctx) throws CommandSyntaxException {
        ServerPlayerEntity a = ctx.getSource().getPlayer();
        if (a == null) {
            reply(ctx.getSource(), HugMod.config().msg("players-only"));
            return 0;
        }
        ServerPlayerEntity b = EntityArgumentType.getPlayer(ctx, "player");
        HugManager mgr = HugMod.manager();
        if (mgr == null) return 0;
        mgr.tryHug(a, b, HugMod.config().range);
        return 1;
    }
}
