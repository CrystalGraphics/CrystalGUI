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
import java.util.List;

/**
 * Pinning and grouping from a menu: the way to everything {@link LauncherDrag} does without a drag.
 *
 * <p>An application's rows are in {@link MenuId#APPLICATION}, so a taskbar pin offers them as well. A group's are in
 * {@link MenuId#LAUNCHER_GROUP}.</p>
 */
public final class LauncherCommands {

    public static final String PIN_TO_START = "desktop.pinToStart";
    public static final String NEW_GROUP = "desktop.launcher.newGroup";
    public static final String REMOVE_FROM_GROUP = "desktop.launcher.removeFromGroup";
    public static final String OPEN_GROUP = "desktop.launcher.openGroup";
    public static final String RENAME_GROUP = "desktop.launcher.renameGroup";
    public static final String UNGROUP = "desktop.launcher.ungroup";
    public static final String UNPIN_GROUP = "desktop.launcher.unpinGroup";
    /** The prefix of the row that adds an application to a group, followed by the group's key. */
    public static final String ADD_TO_GROUP = "desktop.launcher.addToGroup";

    /** Add to group ▸: each group, then New group. */
    public static final MenuId ADD_TO_GROUP_MENU = MenuId.of("launcher/add-to-group");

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
        registry.register(Command.of(REMOVE_FROM_GROUP, "Remove from group")
                .menu(MenuId.APPLICATION, "8_group", 20)
                .run(context -> {
                    LauncherPins.Group group = groupOf(context);
                    if (group != null) pins(context).place(kind(context).id(), after(pins(context), group.key()));
                })
                .shownWhen(context -> groupOf(context) != null)
                .enabledWhen(context -> groupOf(context) != null));
        registry.register(Command.of(NEW_GROUP, "New group")
                .menu(ADD_TO_GROUP_MENU, "2_new", 0)
                .run(context -> {
                    LauncherPins pins = pins(context);
                    if (pins == null || kind(context) == null) return;
                    launcher(context).openGroup(pins.newGroup(kind(context).id()), true);
                })
                .enabledWhen(context -> kind(context) != null));
        registry.contributeMenu(MenuId.APPLICATION, (menu, context) -> isPinned(context)
                ? List.of(new MenuEntry.Submenu(ADD_TO_GROUP_MENU, "Add to group", "8_group", 10)) : List.of());
        registry.contributeMenu(ADD_TO_GROUP_MENU, LauncherCommands::groupRows);

        group(registry, OPEN_GROUP, "Open", null, "1_open", 0,
                (context, group) -> launcher(context).openGroup(group.key(), false));
        group(registry, RENAME_GROUP, "Rename", "crystalgui:actions/rename", "2_group", 0,
                (context, group) -> launcher(context).openGroup(group.key(), true));
        group(registry, UNGROUP, "Ungroup", null, "2_group", 10, (context, group) -> pins(context).ungroup(group.key()));
        group(registry, UNPIN_GROUP, "Unpin from Start", "crystalgui:actions/pin", "3_unpin", 0,
                (context, group) -> pins(context).unpinGroup(group.key()));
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

    /** Every group the application isn't in. */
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
