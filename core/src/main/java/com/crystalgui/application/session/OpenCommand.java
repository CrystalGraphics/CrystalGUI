package com.crystalgui.application.session;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import javax.annotation.Nullable;

import com.crystalgraphics.net.CgNetwork;
import com.crystalgraphics.net.CgPermission;
import com.crystalgraphics.net.CgPeer;
import com.crystalgraphics.platform.command.CgBrigadier;
import com.crystalgraphics.platform.command.CgCommandSource;
import com.crystalgraphics.platform.command.CgCommands;
import com.crystalgui.application.ApplicationKind;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;

/**
 * {@code /cgui open <player> <app> [page]}: opens an application for a player, at a page, on the server. Every kind
 * declared with {@link ApplicationKind.Builder#openedBy} can be opened this way.
 *
 * <pre>{@code
 * /cgui open Alex mybank:bank history       an operator opens Alex's bank at its history
 * /cgui open me mybank:bank                 a player opens their own
 * }</pre>
 *
 * <ul>
 *   <li>{@code me} is the sender. Opening for oneself needs nothing; for another player, {@link #OPEN}, operators by
 *       default. The console may open for anyone.</li>
 *   <li>The page is the kind's to read: a route's name for a kind of pages, a variant for another.</li>
 * </ul>
 */
public final class OpenCommand {

    /** Opening an application for another player. */
    public static final CgPermission OPEN = CgPermission.define("crystalgui:app.open")
            .defaultsTo(CgPermission.OPERATORS).describedAs("Open an application for another player").build();

    private static final Map<String, ApplicationKind> OPENABLE = new ConcurrentHashMap<>();
    private static boolean registered;

    private OpenCommand() {
    }

    /** Registers the command, once; where the platform has Brigadier. */
    public static synchronized void register() {
        if (registered || !CgBrigadier.present()) return;
        registered = true;
        CgCommands.server(new Command());
    }

    /** A kind the command opens; what {@code openedBy}'s build calls. */
    public static void openable(ApplicationKind kind) {
        OPENABLE.put(kind.id(), kind);
    }

    /**
     * Opens {@code app} for {@code target} at {@code page} as {@code sender} asks; null when it opened, else why not.
     * The command's whole decision, apart from Brigadier.
     */
    @Nullable
    public static String open(@Nullable UUID sender, String target, String app, String page) {
        ApplicationKind kind = OPENABLE.get(app);
        if (kind == null) return "no application " + app + " opens by command";
        UUID player = target.equals("me") ? sender : byName(target);
        if (player == null) return target.equals("me") ? "only a player is 'me'" : "no player " + target;
        if (sender != null && !sender.equals(player)) {
            CgPeer peer = CgNetwork.peer(sender);
            if (peer == null || !peer.has(OPEN)) return "you may not open " + app + " for another player";
        }
        AppSession session = kind.opener().open(player, page);
        return session != null && session.isOpen() ? null : app + " did not open for " + target;
    }

    @Nullable
    private static UUID byName(String name) {
        UUID[] found = {null};
        CgNetwork.forEachPlayer(id -> {
            CgPeer peer = CgNetwork.peer(id);
            if (peer != null && peer.name().toLowerCase(Locale.ROOT).equals(name.toLowerCase(Locale.ROOT))) found[0] = id;
        });
        return found[0];
    }

    private static final class Command implements CgCommands.Contribution {
        @Override
        public <S> void build(CommandDispatcher<S> dispatcher, Function<S, CgCommandSource> view) {
            // the id holds a colon, which Brigadier's unquoted word refuses: the rest of the line is "<app> [page]"
            dispatcher.register(LiteralArgumentBuilder.<S>literal("cgui").then(LiteralArgumentBuilder.<S>literal("open")
                    .then(RequiredArgumentBuilder.<S, String>argument("player", StringArgumentType.word())
                            .then(RequiredArgumentBuilder.<S, String>argument("app", StringArgumentType.greedyString())
                                    .executes(ctx -> {
                                        CgCommandSource source = view.apply(ctx.getSource());
                                        String[] rest = StringArgumentType.getString(ctx, "app").trim().split("\\s+", 2);
                                        String refused = open(source.id(), StringArgumentType.getString(ctx, "player"),
                                                rest[0], rest.length > 1 ? rest[1] : "");
                                        if (refused != null) {
                                            source.fail(refused);
                                            return 0;
                                        }
                                        return 1;
                                    })))));
        }
    }
}
