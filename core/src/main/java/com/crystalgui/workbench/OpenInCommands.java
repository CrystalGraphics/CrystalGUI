package com.crystalgui.workbench;

import com.crystalgui.core.SystemFiles;
import com.crystalgui.core.collection.pick.QuickPickEntry;
import com.crystalgui.core.collection.pick.QuickPickItem;
import com.crystalgui.core.command.Command;
import com.crystalgui.core.command.CommandContext;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.command.MenuId;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.workbench.chrome.palette.QuickPick;
import com.crystalgui.workbench.dock.DockTab;
import com.crystalgui.workbench.explorer.ProjectFileTree;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import org.jetbrains.annotations.Nullable;

/**
 * {@code Open In}: the file or folder under the menu, shown by this computer. Greyed for a file that is not on it, such
 * as one served by another machine.
 */
public final class OpenInCommands {

    public static final String EXPLORER = "openIn.explorer";
    public static final String APPLICATION = "openIn.application";
    public static final String PATH_POPUP = "openIn.pathPopup";
    public static final String TERMINAL = "openIn.terminal";

    private OpenInCommands() {
    }

    public static void register() {
        Commands.process().contribute(OpenInCommands.class, OpenInCommands::declare);
    }

    private static void declare(Commands registry) {
        registry.register(on(Command.of(EXPLORER, SystemFiles.managerName()), 10)
                .binding("F5")
                .run(context -> with(context, SystemFiles::reveal))
                .enabledWhen(OpenInCommands::onThisComputer));
        registry.register(on(Command.of(APPLICATION, "Open in Associated Application"), 20)
                .run(context -> with(context, SystemFiles::open))
                .enabledWhen(OpenInCommands::onThisComputer));
        registry.register(on(Command.of(PATH_POPUP, "Path Popup"), 30)
                .binding("Mod+Alt+F12")
                .run(OpenInCommands::pathPopup)
                .enabledWhen(OpenInCommands::onThisComputer));
        registry.register(on(Command.of(TERMINAL, "Terminal"), 40)
                .run(context -> with(context, SystemFiles::terminal))
                .enabledWhen(OpenInCommands::onThisComputer));
    }

    private static Command on(Command command, int order) {
        return command
                .menu(MenuId.EDITOR_TAB_OPEN_IN, "2_computer", order)
                .menu(MenuId.EXPLORER_OPEN_IN, "2_computer", order)
                .menu(MenuId.FILE_ROW_OPEN_IN, "2_computer", order)
                .menu(MenuId.EDITOR_OPEN_IN, "2_computer", order);
    }

    /** What the command is about: the tree's selection, else the tab, else the file in front. */
    @Nullable
    private static Resource target(CommandContext context) {
        Resource pressed = context.data().get(Workbench.MENU_FILE);
        if (pressed != null) return pressed;
        for (UIElement at = UIElement.sourceOf(context); at != null; at = at.parentElement()) {
            if (at instanceof ProjectFileTree tree) {
                CgPath selected = tree.selectedPath();
                return selected == null ? null : Resource.of(selected);
            }
        }
        DockTab tab = DockTab.of(context);
        if (tab != null) return DocumentTabs.viewedResource(tab.panel());
        Workbench workbench = context.data().get(Workbench.WORKBENCH);
        return workbench == null ? null : workbench.activeResource();
    }

    @Nullable
    private static Path diskPath(CommandContext context) {
        Workbench workbench = context.data().get(Workbench.WORKBENCH);
        Resource target = workbench == null ? null : target(context);
        return target == null ? null : workbench.workspace().diskPath(target);
    }

    private static boolean onThisComputer(CommandContext context) {
        return diskPath(context) != null;
    }

    private static void with(CommandContext context, Consumer<Path> action) {
        Path path = diskPath(context);
        if (path != null) action.accept(path);
    }

    /** The path and every folder above it; the one picked is shown in the file manager. */
    private static void pathPopup(CommandContext context) {
        Path path = diskPath(context);
        UIElement source = UIElement.sourceOf(context);
        UIDocument window = source == null ? null : source.document();
        if (path == null || window == null) return;
        List<Path> chain = new ArrayList<>();
        List<QuickPickItem> items = new ArrayList<>();
        for (Path at = path; at != null; at = at.getParent()) {
            Path name = at.getFileName();
            items.add(QuickPickItem.of(Integer.toString(chain.size()), name == null ? at.toString() : name.toString()));
            chain.add(at);
        }
        QuickPick pick = new QuickPick();
        pick.setTitle("File Path");
        pick.setPlaceholder("Folder");
        // Nearest first, which the picker's own sorting would undo
        pick.setSource((query, sink) -> {
            String typed = query.isEmpty() ? "" : query.text().toLowerCase(Locale.ROOT);
            for (QuickPickItem item : items) {
                if (item.label().toLowerCase(Locale.ROOT).contains(typed)) sink.accept(QuickPickEntry.plain(item));
            }
        });
        pick.onAccepted.connect(id -> SystemFiles.reveal(chain.get(Integer.parseInt(id))));
        pick.onClosed.connect(() -> pick.resultList().dispose());
        Workbench workbench = context.data().get(Workbench.WORKBENCH);
        if (workbench != null) {
            FileRowMenu.attach(pick, workbench, id -> LocalFiles.resource(chain.get(Integer.parseInt(id))));
        }
        pick.removeWhenHidden();
        pick.open(window);
    }
}
