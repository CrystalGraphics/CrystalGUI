package com.crystalgui.desktop.launcher;

import com.crystalgui.application.ApplicationKind;
import com.crystalgui.core.command.Command;
import com.crystalgui.core.command.CommandContext;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.command.MenuEntry;
import com.crystalgui.core.command.MenuId;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.window.WindowCommands;
import com.crystalgui.ui.dom.UIElement;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiPredicate;

/**
 * Pinning, and arranging folders, from a menu: the way to everything {@link LauncherDrag} does without a drag.
 *
 * <p>An application's rows are in {@link MenuId#APPLICATION}. Pin to Start is on the taskbar as well; the rest are only in
 * the launcher, where the pinned ones are called folders and All apps' categories. A folder's are in
 * {@link MenuId#LAUNCHER_GROUP} and {@link MenuId#LAUNCHER_FOLDER}, and those of the space round them in
 * {@link MenuId#LAUNCHER_PINNED} and {@link MenuId#LAUNCHER_APPS}.</p>
 */
public final class LauncherCommands {

    public static final String PIN_TO_START = "desktop.pinToStart";
    public static final String NEW_GROUP = "desktop.launcher.newGroup";
    public static final String REMOVE_FROM_GROUP = "desktop.launcher.removeFromGroup";
    public static final String OPEN_GROUP = "desktop.launcher.openGroup";
    public static final String RENAME_GROUP = "desktop.launcher.renameGroup";
    public static final String UNGROUP = "desktop.launcher.ungroup";
    public static final String UNPIN_GROUP = "desktop.launcher.unpinGroup";
    /** The prefix of the row that adds an application to a pinned folder, followed by its key. */
    public static final String ADD_TO_GROUP = "desktop.launcher.addToGroup";

    /** Move to folder, on the board: each pinned folder, then New folder. */
    public static final MenuId ADD_TO_GROUP_MENU = MenuId.of("launcher/add-to-group");

    public static final String NEW_FOLDER = "desktop.launcher.newFolder";
    public static final String PUT_BACK = "desktop.launcher.putBack";
    public static final String OPEN_FOLDER = "desktop.launcher.openFolder";
    public static final String RENAME_FOLDER = "desktop.launcher.renameFolder";
    public static final String DELETE_FOLDER = "desktop.launcher.deleteFolder";
    public static final String NEW_EMPTY_FOLDER = "desktop.launcher.newEmptyFolder";
    public static final String PUT_ALL_BACK = "desktop.launcher.putAllBack";
    public static final String NEW_EMPTY_GROUP = "desktop.launcher.newEmptyGroup";
    public static final String SORT_PINNED = "desktop.launcher.sortPinned";
    /** The prefix of the row that shows All apps another way, followed by {@link LauncherView#id}. */
    public static final String VIEW = "desktop.launcher.view";
    /** The prefix of the row that moves an application to a folder of All apps, followed by the folder's name. */
    public static final String MOVE_TO_FOLDER = "desktop.launcher.moveToFolder";

    /** Move to category, in All apps: each folder, New category and Put back. */
    public static final MenuId MOVE_TO_FOLDER_MENU = MenuId.of("launcher/move-to-folder");

    private LauncherCommands() {
    }

    /** Once, however often it is asked. */
    static void register() {
        Commands.process().contribute(LauncherCommands.class, LauncherCommands::declare);
    }

    private static void declare(Commands registry) {
        registry.register(Command.of(PIN_TO_START, "Pin to Start")
                .icon("crystalgui:actions/pin")
                .menu(MenuId.APPLICATION, WindowCommands.GROUP_CLOSE, 3)
                .run(context -> {
                    LauncherPins pins = pins(context);
                    ApplicationKind kind = kind(context);
                    if (pins == null || kind == null) return;
                    if (pins.isPinned(kind.id())) pins.unpin(kind.id());
                    else pins.pin(kind.id());
                })
                .shownWhen(context -> kind(context) != null)
                .enabledWhen(context -> kind(context) != null)
                .toggledWhen(context -> isPinned(context))
                .whenToggled("crystalgui:actions/pin", "Unpin from Start"));
        registry.register(Command.of(REMOVE_FROM_GROUP, "Take out of folder")
                .menu(MenuId.APPLICATION, "8_group", 20)
                .run(context -> {
                    LauncherPins.Group group = groupOf(context);
                    if (group != null) pins(context).place(kind(context).id(), after(pins(context), group.key()));
                })
                .shownWhen(context -> onBoard(context) && groupOf(context) != null)
                .enabledWhen(context -> groupOf(context) != null));
        registry.register(Command.of(NEW_GROUP, "New folder")
                .menu(ADD_TO_GROUP_MENU, "2_new", 0)
                .run(context -> {
                    LauncherPins pins = pins(context);
                    if (pins == null || kind(context) == null) return;
                    launcher(context).openGroup(pins.newGroup(kind(context).id()), true);
                })
                .enabledWhen(context -> kind(context) != null));
        registry.contributeMenu(MenuId.APPLICATION, (menu, context) -> onBoard(context) && isPinned(context)
                ? List.of(new MenuEntry.Submenu(ADD_TO_GROUP_MENU, "Move to folder", "8_group", 10))
                : inAllApps(context) ? List.of(new MenuEntry.Submenu(MOVE_TO_FOLDER_MENU, "Move to category", "8_group", 10))
                : List.of());
        registry.contributeMenu(ADD_TO_GROUP_MENU, LauncherCommands::groupRows);
        registry.contributeMenu(MOVE_TO_FOLDER_MENU, LauncherCommands::folderRows);
        registry.register(Command.of(NEW_FOLDER, "New category")
                .menu(MOVE_TO_FOLDER_MENU, "2_new", 0)
                .run(context -> {
                    String name = make(launcher(context));
                    launcher(context).folders().move(listed(context), name);
                    launcher(context).openFolder(name, true);
                })
                .enabledWhen(context -> listed(context) != null));
        registry.register(Command.of(PUT_BACK, "Put back")
                .menu(MOVE_TO_FOLDER_MENU, "3_back", 0)
                .run(context -> launcher(context).folders().putBack(listed(context).id()))
                .shownWhen(LauncherCommands::isMoved)
                .enabledWhen(LauncherCommands::isMoved));

        folder(registry, OPEN_FOLDER, "Open", null, "1_open", (launcher, name) -> launcher.openFolder(name, false),
                (launcher, name) -> true);
        folder(registry, RENAME_FOLDER, "Rename", "crystalgui:actions/rename", "2_folder",
                (launcher, name) -> launcher.openFolder(name, true), Launcher::isOwn);
        folder(registry, DELETE_FOLDER, "Delete category", "crystalgui:actions/delete", "3_delete",
                (launcher, name) -> launcher.folders().delete(name), Launcher::isOwn);
        registry.register(Command.of(NEW_EMPTY_FOLDER, "New category")
                .icon("crystalgui:actions/add-folder")
                .menu(MenuId.LAUNCHER_APPS, "1_new", 0)
                .menu(MenuId.LAUNCHER_FOLDER, "4_new", 0)
                .run(context -> launcher(context).openFolder(make(launcher(context)), true))
                .shownWhen(LauncherCommands::hasFolders)
                .enabledWhen(LauncherCommands::hasFolders));
        registry.register(Command.of(PUT_ALL_BACK, "Put every app back")
                .icon("crystalgui:actions/undo")
                .menu(MenuId.LAUNCHER_APPS, "2_back", 0)
                .run(context -> launcher(context).folders().putAllBack())
                .shownWhen(LauncherCommands::hasFolders)
                .enabledWhen(context -> hasFolders(context) && !launcher(context).folders().moved().isEmpty()));
        for (LauncherView view : LauncherView.values()) {
            registry.register(Command.of(VIEW + "." + view.id(), view.label())
                    .menu(MenuId.LAUNCHER_VIEW, "1_view", view.ordinal())
                    .run(context -> launcher(context).folders().show(view))
                    .enabledWhen(context -> desktop(context) != null)
                    .toggledWhen(context -> desktop(context) != null && launcher(context).folders().view() == view));
        }
        registry.contributeMenu(MenuId.LAUNCHER_APPS, (menu, context) ->
                List.of(new MenuEntry.Submenu(MenuId.LAUNCHER_VIEW, "View", "0_view", 0)));
        registry.register(Command.of(NEW_EMPTY_GROUP, "New folder")
                .icon("crystalgui:actions/add-folder")
                .menu(MenuId.LAUNCHER_PINNED, "1_new", 0)
                .run(context -> launcher(context).openGroup(pins(context).newGroup(), true))
                .enabledWhen(context -> pins(context) != null));
        registry.register(Command.of(SORT_PINNED, "Sort by name")
                .menu(MenuId.LAUNCHER_PINNED, "2_sort", 0)
                .run(context -> pins(context).sort(Comparator.comparing(item -> nameOf(context, item), String.CASE_INSENSITIVE_ORDER)))
                .enabledWhen(context -> pins(context) != null && pins(context).items().size() > 1));

        group(registry, OPEN_GROUP, "Open", null, "1_open", 0,
                (context, group) -> launcher(context).openGroup(group.key(), false));
        group(registry, RENAME_GROUP, "Rename", "crystalgui:actions/rename", "2_group", 0,
                (context, group) -> launcher(context).openGroup(group.key(), true));
        group(registry, UNGROUP, "Take everything out", null, "2_group", 10, (context, group) -> pins(context).ungroup(group.key()));
        group(registry, UNPIN_GROUP, "Unpin from Start", "crystalgui:actions/pin", "3_unpin", 0,
                (context, group) -> pins(context).unpinGroup(group.key()));
    }

    private interface OnFolder {
        void run(Launcher launcher, String name);
    }

    /** A row of a folder of All apps, there when {@code when} says so of the launcher and the folder's name. */
    private static void folder(Commands registry, String id, String label, @Nullable String icon, String section,
                               OnFolder action, BiPredicate<Launcher, String> when) {
        registry.register(Command.of(id, label).icon(icon).menu(MenuId.LAUNCHER_FOLDER, section, 0)
                .run(context -> action.run(launcher(context), context.data().get(LauncherFolder.FOLDER)))
                .shownWhen(context -> hasFolder(context, when))
                .enabledWhen(context -> hasFolder(context, when)));
    }

    private static boolean hasFolder(CommandContext context, BiPredicate<Launcher, String> when) {
        String name = context.data().get(LauncherFolder.FOLDER);
        return name != null && desktop(context) != null && when.test(launcher(context), name);
    }

    private interface OnGroup {
        void run(CommandContext context, LauncherPins.Group group);
    }

    private static void group(Commands registry, String id, String label, @Nullable String icon, String section, int order,
                              OnGroup action) {
        registry.register(Command.of(id, label).icon(icon).menu(MenuId.LAUNCHER_GROUP, section, order)
                .run(context -> {
                    LauncherPins.Group group = context.data().get(LauncherTile.GROUP);
                    if (group != null && pins(context) != null) action.run(context, group);
                })
                .enabledWhen(context -> context.data().get(LauncherTile.GROUP) != null));
    }

    /** Every folder of All apps the application isn't in. */
    private static List<MenuEntry> folderRows(MenuId menu, CommandContext context) {
        ApplicationKind kind = listed(context);
        List<MenuEntry> out = new ArrayList<>();
        if (kind == null) return out;
        Launcher launcher = launcher(context);
        for (String name : launcher.folderNames()) {
            if (name.equals(launcher.folders().folderOf(kind))) continue;
            out.add(MenuEntry.Item.of(Command.of(MOVE_TO_FOLDER + "." + name, name)
                    .run(() -> launcher.folders().move(kind, name)), "1_folders", out.size()));
        }
        return out;
    }

    /** A folder of All apps with nothing in it, and a name nothing else has. */
    private static String make(Launcher launcher) {
        String name = unused("New category", launcher.folderNames());
        launcher.folders().make(name);
        return name;
    }

    private static String nameOf(CommandContext context, LauncherPins.Item item) {
        if (item instanceof LauncherPins.Group group) return group.name();
        ApplicationKind kind = desktop(context).applications().byId(item.key());
        return kind == null ? item.key() : kind.displayName();
    }

    private static String unused(String name, List<String> taken) {
        String out = name;
        for (int i = 2; taken.contains(out); i++) out = name + " " + i;
        return out;
    }

    /** Every pinned folder the application isn't in. */
    private static List<MenuEntry> groupRows(MenuId menu, CommandContext context) {
        LauncherPins pins = pins(context);
        ApplicationKind kind = kind(context);
        List<MenuEntry> out = new ArrayList<>();
        if (pins == null || kind == null) return out;
        for (LauncherPins.Group group : pins.groups()) {
            if (group.apps().contains(kind.id())) continue;
            out.add(MenuEntry.Item.of(Command.of(ADD_TO_GROUP + "." + group.key(), group.name())
                    .run(() -> pins.group(group.key(), kind.id())), "1_groups", out.size()));
        }
        return out;
    }

    /** What follows {@code key} on the board, or null at the end. */
    @Nullable
    private static String after(LauncherPins pins, String key) {
        List<LauncherPins.Item> items = pins.items();
        for (int i = 0; i < items.size() - 1; i++) if (items.get(i).key().equals(key)) return items.get(i + 1).key();
        return null;
    }

    @Nullable
    private static Desktop desktop(CommandContext context) {
        UIElement element = UIElement.sourceOf(context);
        return element == null ? null : Desktop.ifPresent(element.document());
    }

    private static Launcher launcher(CommandContext context) {
        return desktop(context).taskbar().start().launcher();
    }

    @Nullable
    private static LauncherPins pins(CommandContext context) {
        Desktop desktop = desktop(context);
        return desktop == null ? null : desktop.launcherPins();
    }

    /** The application the command is about, when it is installed here and may be pinned. */
    @Nullable
    private static ApplicationKind kind(CommandContext context) {
        Desktop desktop = desktop(context);
        ApplicationKind kind = context.data().get(ApplicationKind.DATA_KEY);
        if (desktop == null || kind == null) return null;
        ApplicationKind installed = desktop.applications().byId(kind.id());
        return installed != null && installed.isPinnable() ? installed : null;
    }

    /** The application the command is about, when the launcher lists it. */
    @Nullable
    private static ApplicationKind listed(CommandContext context) {
        Desktop desktop = desktop(context);
        ApplicationKind kind = context.data().get(ApplicationKind.DATA_KEY);
        return desktop == null || kind == null ? null : desktop.applications().byId(kind.id());
    }

    private static boolean isMoved(CommandContext context) {
        ApplicationKind kind = listed(context);
        return kind != null && launcher(context).folders().isMoved(kind);
    }

    /** Whether All apps is in folders, and not from A to Z. */
    private static boolean hasFolders(CommandContext context) {
        return desktop(context) != null && launcher(context).folders().view() == LauncherView.CATEGORY;
    }

    /** Whether it was asked on the pinned board, or in a pinned folder. */
    private static boolean onBoard(CommandContext context) {
        LauncherTile tile = tile(context);
        return tile != null && tile.hasClass(LauncherTile.TILE_CLASS) && !launcher(context).isInAllApps(tile);
    }

    /** Whether it was asked on All apps, in one of its folders, or on what a search found, and there are folders. */
    private static boolean inAllApps(CommandContext context) {
        LauncherTile tile = tile(context);
        return tile != null && hasFolders(context)
                && (!tile.hasClass(LauncherTile.TILE_CLASS) || launcher(context).isInAllApps(tile));
    }

    @Nullable
    private static LauncherTile tile(CommandContext context) {
        for (UIElement at = UIElement.sourceOf(context); at != null; at = at.composedParent()) {
            if (at instanceof LauncherTile tile) return tile;
        }
        return null;
    }

    private static boolean isPinned(CommandContext context) {
        ApplicationKind kind = kind(context);
        return kind != null && pins(context).isPinned(kind.id());
    }

    @Nullable
    private static LauncherPins.Group groupOf(CommandContext context) {
        ApplicationKind kind = kind(context);
        return kind == null ? null : pins(context).groupOf(kind.id());
    }
}
