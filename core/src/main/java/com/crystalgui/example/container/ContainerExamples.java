package com.crystalgui.example.container;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import com.crystalgraphics.mc.container.CgItemStorage;
import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgraphics.net.object.CgNetCommand;
import com.crystalgraphics.net.object.CgNetType;
import com.crystalgraphics.platform.command.CgBrigadier;
import com.crystalgraphics.platform.command.CgCommandSource;
import com.crystalgraphics.platform.command.CgCommands;
import com.crystalgraphics.platform.world.CgPlayers;
import com.crystalgraphics.serialization.CgCodecs;
import com.crystalgraphics.serialization.CgObjectCodec;
import com.crystalgui.CrystalGuiPlugins;
import com.crystalgui.application.AppContext;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.Presentation;
import com.crystalgui.application.session.AppSession;
import com.crystalgui.container.ContainerType;
import com.crystalgui.template.UiTemplates;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.game.LabelView;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import javax.annotation.Nullable;
import com.crystalgui.application.session.OpenCommand;

/**
 * Container applications as a mod builds them, from CrystalGUI's public API alone: what the container gauntlets open and the Game
 * Gallery shows. Each player has their own, kept for the session; {@code /cgui open me crystalgui:example_grinder} opens one.
 *
 * <ul>
 *   <li>{@link #GRINDER_APP}: one input that refuses stone, one output that takes nothing in, the player's inventory;
 *       the default shift-click.</li>
 *   <li>{@link #VAULT_APP}: 54 slots laid out as vanilla's six-row chest, bound by name. Its page {@code window} opens it
 *       in a desktop window; {@code shared} one vault for every player, its last slot refused by the server alone, which
 *       {@code /cgui example shared-seal} ends for all.</li>
 *   <li>{@link #ARCHIVE_APP}: 81 slots paged 27 at a time, the page a field of its state and its buttons commands.</li>
 * </ul>
 *
 * Registered only where a gauntlet plays them, or a dedicated server serving one is started with
 * {@code -Dcrystalgui.container.examples=true} ({@link #register}): a shipped jar adds no menu type.
 */
public final class ContainerExamples {

    /** The helpers' command: {@code /cgui example <reset|fill|vault-sample|shared-burst|shared-seal>}. */
    public static final String COMMAND = "cgui example";
    /** Registers them on a server that no gauntlet runs on: a dedicated server its clients test against. */
    public static final String PROPERTY = "crystalgui.container.examples";

    public static ContainerType GRINDER, VAULT, ARCHIVE;
    public static ApplicationKind GRINDER_APP, VAULT_APP, ARCHIVE_APP;

    /** The archive's page: 27 of its 81 slots at a time. */
    public static final int PAGE = 27, PAGES = 3;
    /** Ids a test finds the archive's controls by; the page number shows the state's page, 1 to {@link #PAGES}. */
    public static final String PREVIOUS_ID = "page-previous", NEXT_ID = "page-next", PAGE_ID = "page-number", FIRST_ID = "page-first";

    /** The archive's state: the page shown, 1 to {@link #PAGES}. */
    public static final class Archive {
        public int page = 1;
        /** The page's window over the player's archive: the server's alone, never sent. */
        CgItemStorage.Window window;
        public static final CgObjectCodec<Archive> CODEC = CgCodecs.fieldsOf(Archive.class).readOnly("page").skip("window").build();
    }

    public static final CgNetCommand<Void> PREVIOUS = CgNetCommand.of("previous"), NEXT = CgNetCommand.of("next"),
            FIRST = CgNetCommand.of("first");
    public static CgNetType<Archive> ARCHIVE_STATE;

    private static final Map<UUID, CgItemStorage> GRINDER_INPUTS = new ConcurrentHashMap<>();
    private static final Map<UUID, CgItemStorage> GRINDER_OUTPUTS = new ConcurrentHashMap<>();
    private static final Map<UUID, CgItemStorage> VAULTS = new ConcurrentHashMap<>();
    private static final Map<UUID, Archive> ARCHIVES = new ConcurrentHashMap<>();
    /** The shared vault's slot the server refuses everything in. */
    public static final int SHARED_REFUSED = 53;
    /** How many opens {@code shared-burst} sends in one tick. */
    public static final int BURST = 20;
    private static CgItemStorage SHARED;
    /** The shared vault's validity, as a block broken under it would end it: {@code shared-seal} ends every viewer's. */
    private static volatile boolean sealed;
    /** What marks each archive page's first slot, page 1's one, page 2's two, page 3's three. */
    public static final String[] PAGE_MARKS = {"minecraft:diamond", "minecraft:emerald", "minecraft:gold_ingot"};

    private ContainerExamples() {
    }

    /**
     * The command a gauntlet runs for {@code example}: an example's open ({@code grinder}, {@code vault},
     * {@code vault-window}, {@code shared}, {@code archive}) or a helper.
     */
    public static String command(String example) {
        return switch (example) {
            case "grinder" -> "cgui open me crystalgui:example_grinder";
            case "vault" -> "cgui open me crystalgui:example_vault";
            case "vault-window" -> "cgui open me crystalgui:example_vault window";
            case "shared" -> "cgui open me crystalgui:example_vault shared";
            case "archive" -> "cgui open me crystalgui:example_archive";
            default -> COMMAND + " " + example;
        };
    }

    /** Their types, applications and the command that opens them. Mod construction, both sides; once. */
    public static synchronized void register() {
        if (GRINDER != null) return;
        GRINDER = ContainerType.define("crystalgui:example_grinder")
                .group("input", 1).accepts(stack -> !stack.item().equals("minecraft:stone"))
                .group("output", 1).accepts(ContainerType.NOTHING)
                .playerInventory()
                .build();
        VAULT = ContainerType.define("crystalgui:example_vault")
                .group("vault", 54)
                .playerInventory()
                .build();
        ARCHIVE = ContainerType.define("crystalgui:example_archive")
                .group("page", PAGE)
                .playerInventory()
                .build();
        ARCHIVE_STATE = CgNetType.define("crystalgui:example_archive", Archive.CODEC).commands(PREVIOUS, NEXT, FIRST).build();
        ARCHIVE_STATE.onCommand(PREVIOUS, (archive, player, none) -> turn(archive, archive.page - 1));
        ARCHIVE_STATE.onCommand(NEXT, (archive, player, none) -> turn(archive, archive.page + 1));
        ARCHIVE_STATE.onCommand(FIRST, (archive, player, none) -> turn(archive, 1));
        GRINDER_APP = ApplicationKind.define("crystalgui:example_grinder").title("Grinder").container(GRINDER)
                .presents(Presentation.SCREEN).screen(s -> s.gameScale()).content(app -> page("crystalgui:screens/example_grinder", "Grinder"))
                .openedBy((player, page) -> open(player, "grinder")).build();
        VAULT_APP = ApplicationKind.define("crystalgui:example_vault").title("Large Chest").container(VAULT)
                .presents(Presentation.SCREEN).screen(s -> s.gameScale()).content(app -> page("crystalgui:screens/example_vault", "Large Chest"))
                .openedBy((player, page) -> open(player, switch (page) {
                    case "window" -> "vault-window";
                    case "shared" -> "shared";
                    default -> "vault";
                })).build();
        ARCHIVE_APP = ApplicationKind.define("crystalgui:example_archive").title("Archive").state(ARCHIVE_STATE).container(ARCHIVE)
                .presents(Presentation.SCREEN).screen(s -> s.gameScale()).content(ContainerExamples::archive)
                .openedBy((player, page) -> open(player, "archive")).build();
        CrystalGuiPlugins.add(GRINDER_APP);
        CrystalGuiPlugins.add(VAULT_APP);
        CrystalGuiPlugins.add(ARCHIVE_APP);
        // Brigadier is absent on 1.7.10 and Forge 1.8.9-1.12.2, where nothing opens these anyway
        if (CgBrigadier.present()) CgCommands.server(new Command());
        OpenCommand.register();
    }

    private static UIElement page(String asset, String title) {
        UIElement root = new UIElement();
        UIElement page = UiTemplates.load(asset).inflateInto(root);
        UIElement heading = page.getElementById("title");
        if (heading instanceof LabelView label) label.text().set(title);
        return root;
    }

    /** The archive's page: its slots bound by name, its page number a field, its buttons commands. */
    private static UIElement archive(AppContext app) {
        UIElement root = page("crystalgui:screens/example_archive", "Archive");
        var state = app.state(ARCHIVE_STATE);
        if (root.getElementById(PAGE_ID) instanceof LabelView number) {
            number.text().bindTo(state.value(archive -> archive.page), String::valueOf);
        }
        onPress(root.getElementById(PREVIOUS_ID), () -> state.send(PREVIOUS, null));
        onPress(root.getElementById(NEXT_ID), () -> state.send(NEXT, null));
        Button first = new Button("First page");
        first.setId(FIRST_ID);
        root.append(first);
        onPress(first, () -> state.send(FIRST, null));
        return root;
    }

    // A button's press, or a press on any other element the document laid out as one
    private static void onPress(UIElement element, Runnable action) {
        if (element instanceof Button button) button.attachListener(action);
        else if (element != null) element.onMouseDown.subscribe((el, e) -> action.run(), false, true);
    }

    private static void turn(Archive archive, int page) {
        archive.page = Math.max(1, Math.min(PAGES, page));
        if (archive.window != null) archive.window.start((archive.page - 1) * PAGE);
    }

    /** Opens example {@code name} for the player with profile {@code player}; null for no such example or player. Server. */
    @Nullable
    private static AppSession open(UUID player, String name) {
        Object who = CgPlayers.player(player);
        if (who == null) return null;
        AppSession session;
        switch (name) {
            case "grinder" -> {
                CgItemStorage input = GRINDER_INPUTS.computeIfAbsent(player, id -> CgItemStorage.create(1));
                CgItemStorage output = GRINDER_OUTPUTS.computeIfAbsent(player, id -> CgItemStorage.create(1));
                session = GRINDER_APP.open(player).container(c -> c.storage("input", input).storage("output", output)).show();
            }
            case "vault" -> {
                CgItemStorage vault = VAULTS.computeIfAbsent(player, id -> CgItemStorage.create(54));
                session = VAULT_APP.open(player).container(c -> c.storage("vault", vault)).show();
            }
            case "vault-window" -> {
                // The same vault in a desktop window: the host's container screen under the desktop, the window its panel
                CgItemStorage vault = VAULTS.computeIfAbsent(player, id -> CgItemStorage.create(54));
                session = VAULT_APP.open(player).container(c -> c.storage("vault", vault)).as(Presentation.WINDOW).show();
            }
            case "archive" -> {
                // One storage of three pages; the menu's 27 slots are a window over it, moved by the page's commands
                Archive archive = ARCHIVES.computeIfAbsent(player, id -> {
                    CgItemStorage made = CgItemStorage.create(PAGE * PAGES);
                    for (int p = 0; p < PAGES; p++) made.set(p * PAGE, CgItemStack.of(PAGE_MARKS[p], p + 1));
                    Archive state = new Archive();
                    state.window = CgItemStorage.window(made, PAGE);
                    return state;
                });
                session = ARCHIVE_APP.open(player).on(ARCHIVE_STATE, archive)
                        .container(c -> c.storage("page", archive.window)).show();
            }
            case "shared" -> {
                // One vault for every player; its last slot refused by the server alone, which a client cannot predict
                if (SHARED == null) SHARED = CgItemStorage.create(54);
                sealed = false;
                session = VAULT_APP.open(player)
                        .container(c -> c.storage("vault", SHARED).refuse((slot, stack) -> slot == SHARED_REFUSED))
                        .stillValid(() -> !sealed)
                        .show();
            }
            default -> {
                return null;
            }
        }
        return session;
    }

    /** {@code /cgui example}: {@code fill} fills the player's hotbar, {@code reset} empties their examples, {@code shared-seal} ends the shared vault. */
    private static final class Command implements CgCommands.Contribution {

        @Override
        public <S> void build(CommandDispatcher<S> dispatcher, Function<S, CgCommandSource> view) {
            LiteralArgumentBuilder<S> root = LiteralArgumentBuilder.<S>literal("example");
            // The player's examples emptied, as a run that found them filled by another starts
            root.then(LiteralArgumentBuilder.<S>literal("reset").executes(ctx -> {
                UUID id = view.apply(ctx.getSource()).id();
                if (id == null) return 0;
                GRINDER_INPUTS.remove(id);
                GRINDER_OUTPUTS.remove(id);
                VAULTS.remove(id);
                ARCHIVES.remove(id);
                return 1;
            }));
            // What the stimulus puts in a vanilla chest: the vault holds the same, for a picture against it
            root.then(LiteralArgumentBuilder.<S>literal("vault-sample").executes(ctx -> {
                UUID id = view.apply(ctx.getSource()).id();
                if (id == null) return 0;
                CgItemStorage vault = VAULTS.computeIfAbsent(id, made -> CgItemStorage.create(54));
                vault.set(0, CgItemStack.of("minecraft:cobblestone", 8));    // each half's first slot, as a double chest's
                vault.set(27, CgItemStack.of("minecraft:cobblestone", 8));
                return 1;
            }));
            // The shared vault opened BURST times in one server tick: as many opens, back to back
            root.then(LiteralArgumentBuilder.<S>literal("shared-burst").executes(ctx -> {
                UUID id = view.apply(ctx.getSource()).id();
                if (id == null) return 0;
                for (int i = 0; i < BURST; i++) {
                    AppSession opened = open(id, "shared");
                    if (opened == null || !opened.isOpen()) return 0;
                }
                return 1;
            }));
            // The shared vault no longer valid: every viewer's session ends, as for a broken block
            root.then(LiteralArgumentBuilder.<S>literal("shared-seal").executes(ctx -> {
                sealed = true;
                return 1;
            }));
            // The player's hotbar as the multiplayer test needs it, without an operator's /item: cobblestone, then stone
            root.then(LiteralArgumentBuilder.<S>literal("fill").executes(ctx -> {
                UUID id = view.apply(ctx.getSource()).id();
                Object who = id == null ? null : CgPlayers.player(id);
                if (who == null) return 0;
                CgItemStorage inventory = CgItemStorage.of(who);
                inventory.set(0, CgItemStack.of("minecraft:cobblestone", 64));
                inventory.set(1, CgItemStack.of("minecraft:stone", 4));
                inventory.changed();
                return 1;
            }));
            dispatcher.register(LiteralArgumentBuilder.<S>literal("cgui").then(root));
        }
    }
}
