package com.crystalgui.example.container;

import com.crystalgraphics.mc.container.CgItemStorage;
import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgraphics.platform.command.CgBrigadier;
import com.crystalgraphics.platform.command.CgCommandSource;
import com.crystalgraphics.platform.command.CgCommands;
import com.crystalgraphics.platform.world.CgPlayers;
import com.crystalgui.container.ContainerType;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * Containers as a mod builds them, from CrystalGUI's public API alone: what GS9's gauntlets open and the Game Gallery
 * shows. Each player has their own, kept for the session; {@code /cgui-example grinder} opens one.
 *
 * <ul>
 *   <li>{@link #GRINDER}: one input that refuses stone, one output that takes nothing in, the player's inventory, a data
 *       slot; the default shift-click.</li>
 *   <li>{@link #VAULT}: 54 slots in vanilla's six-row chest screen, its slots bound by name. {@code shared} opens one
 *       vault for every player, its last slot refused by the server alone; {@code shared-seal} ends it for all.</li>
 *   <li>{@link #ARCHIVE}: 81 slots paged 27 at a time by the menu's two buttons, the page a data slot; a networked
 *       window beside the slots ({@link ArchivePanel}) shows the page and goes back to the first.</li>
 * </ul>
 *
 * Registered only where a gauntlet plays them, or a dedicated server serving one is started with
 * {@code -Dcrystalgui.container.examples=true} ({@link #register}): a shipped jar adds no menu type.
 */
public final class ContainerExamples {

    public static final String COMMAND = "cgui-example";
    /** Registers them on a server that no gauntlet runs on: a dedicated server its clients test against. */
    public static final String PROPERTY = "crystalgui.container.examples";

    public static ContainerType GRINDER, VAULT, ARCHIVE;

    /** The archive's page: 27 of its 81 slots at a time. */
    public static final int PAGE = 27, PAGES = 3;
    /** The archive's buttons ({@code menu-button-0} and {@code -1} in its document). */
    public static final int PREVIOUS = 0, NEXT = 1;

    private static final Map<UUID, CgItemStorage> GRINDER_INPUTS = new ConcurrentHashMap<>();
    private static final Map<UUID, CgItemStorage> GRINDER_OUTPUTS = new ConcurrentHashMap<>();
    private static final Map<UUID, CgItemStorage> VAULTS = new ConcurrentHashMap<>();
    private static final Map<UUID, CgItemStorage> ARCHIVES = new ConcurrentHashMap<>();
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

    /** Their types and the command that opens them. Mod construction, both sides; once. */
    public static synchronized void register() {
        if (GRINDER != null) return;
        GRINDER = ContainerType.builder("crystalgui:example_grinder")
                .group("input", 1).accepts(stack -> !stack.item().equals("minecraft:stone"))
                .group("output", 1).accepts(ContainerType.NOTHING)
                .playerInventory()
                .data("progress")
                .screen("crystalgui:screens/example_grinder")
                .register();
        VAULT = ContainerType.builder("crystalgui:example_vault")
                .group("vault", 54)
                .playerInventory()
                .screen("crystalgui:screens/example_vault")
                .register();
        ARCHIVE = ContainerType.builder("crystalgui:example_archive")
                .group("page", PAGE)
                .playerInventory()
                .data("page")
                .screen("crystalgui:screens/example_archive")
                .register();
        // Brigadier is absent on 1.7.10 and Forge 1.8.9-1.12.2, where nothing opens these anyway
        if (CgBrigadier.present()) CgCommands.server(new Command());
    }

    /** Opens example {@code name} for the player with profile {@code player}; false for no such example or player. Server. */
    public static boolean open(UUID player, String name) {
        Object who = CgPlayers.player(player);
        if (who == null) return false;
        switch (name) {
            case "grinder" -> {
                CgItemStorage input = GRINDER_INPUTS.computeIfAbsent(player, id -> CgItemStorage.create(1));
                CgItemStorage output = GRINDER_OUTPUTS.computeIfAbsent(player, id -> CgItemStorage.create(1));
                return GRINDER.open(who).storage("input", input).storage("output", output)
                        .data("progress", () -> input.get(0).count() * 10)
                        .show("Grinder");
            }
            case "vault" -> {
                CgItemStorage vault = VAULTS.computeIfAbsent(player, id -> CgItemStorage.create(54));
                return VAULT.open(who).storage("vault", vault).show("Large Chest");
            }
            case "archive" -> {
                // One storage of three pages; the menu's 27 slots are a window over it, moved by two buttons
                CgItemStorage archive = ARCHIVES.computeIfAbsent(player, id -> {
                    CgItemStorage made = CgItemStorage.create(PAGE * PAGES);
                    for (int p = 0; p < PAGES; p++) made.set(p * PAGE, CgItemStack.of(PAGE_MARKS[p], p + 1));
                    return made;
                });
                CgItemStorage.Window page = CgItemStorage.window(archive, PAGE);
                return ARCHIVE.open(who).storage("page", page)
                        .onButton(PREVIOUS, () -> page.start(Math.max(0, page.start() - PAGE)))
                        .onButton(NEXT, () -> page.start(Math.min(PAGE * (PAGES - 1), page.start() + PAGE)))
                        .data("page", () -> page.start() / PAGE + 1)
                        .window(ArchivePanel.TYPE, page)
                        .show("Archive");
            }
            case "shared" -> {
                // One vault for every player; its last slot refused by the server alone, which a client cannot predict
                if (SHARED == null) SHARED = CgItemStorage.create(54);
                sealed = false;
                return VAULT.open(who).storage("vault", SHARED)
                        .refuse((slot, stack) -> slot == SHARED_REFUSED)
                        .stillValid(() -> !sealed)
                        .show("Shared Vault");
            }
            default -> {
                return false;
            }
        }
    }

    /** {@code /cgui-example <grinder|vault|archive|shared>}: opens it for the player who ran it; {@code fill} fills theirs, {@code shared-seal} ends the shared vault. */
    private static final class Command implements CgCommands.Contribution {

        @Override
        public <S> void build(CommandDispatcher<S> dispatcher, Function<S, CgCommandSource> view) {
            LiteralArgumentBuilder<S> root = LiteralArgumentBuilder.<S>literal(COMMAND);
            for (String name : new String[]{"grinder", "vault", "archive", "shared"}) {
                root.then(LiteralArgumentBuilder.<S>literal(name).executes(ctx -> {
                    CgCommandSource source = view.apply(ctx.getSource());
                    UUID id = source.id();
                    if (id == null || !open(id, name)) {
                        source.fail("cannot open " + name + " here");
                        return 0;
                    }
                    return 1;
                }));
            }
            // What the stimulus puts in a vanilla chest: the vault holds the same, for a picture against it
            root.then(LiteralArgumentBuilder.<S>literal("vault-sample").executes(ctx -> {
                UUID id = view.apply(ctx.getSource()).id();
                if (id == null) return 0;
                CgItemStorage vault = VAULTS.computeIfAbsent(id, made -> CgItemStorage.create(54));
                vault.set(0, CgItemStack.of("minecraft:cobblestone", 8));    // each half's first slot, as a double chest's
                vault.set(27, CgItemStack.of("minecraft:cobblestone", 8));
                return 1;
            }));
            // The shared vault opened BURST times in one server tick: as many opens, each with its spec, back to back
            root.then(LiteralArgumentBuilder.<S>literal("shared-burst").executes(ctx -> {
                UUID id = view.apply(ctx.getSource()).id();
                if (id == null) return 0;
                for (int i = 0; i < BURST; i++) if (!open(id, "shared")) return 0;
                return 1;
            }));
            // The shared vault no longer valid: the game closes it for every viewer, as for a broken block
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
            dispatcher.register(root);
        }
    }
}
