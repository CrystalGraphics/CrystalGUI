package com.crystalgui.workbench;

import com.crystalgui.core.notify.Notification;
import com.crystalgui.core.notify.Notifications;
import com.crystalgui.ui.service.UiClipboard;
import java.nio.file.Path;
import javax.annotation.Nullable;

import com.crystalgui.core.command.ActionIcons;
import com.crystalgui.core.command.Command;
import com.crystalgui.core.command.CommandContext;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.command.MenuId;
import com.crystalgui.document.DocumentState;
import com.crystalgui.document.EditorInput;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.overlay.InputDialog;
import com.crystalgui.workbench.dock.DockTab;
import com.crystalgui.workbench.dock.layout.DockPanelRef;
import com.crystalgui.workbench.editor.EditorService;
import com.crystalgui.workbench.explorer.ExplorerCommands;
import com.crystalgui.workbench.explorer.ProjectFileTree;

/**
 * What an editor tab's menu offers about the DOCUMENT it shows — the half of IntelliJ's tab menu the dock cannot answer,
 * since it knows panels and not files. The dock's own half is {@code DockCommands}; both take their tab from
 * {@link DockTab}.
 *
 * <pre>{@code
 * EditorTabCommands.register();   // global; the workbench is resolved from the data context
 * }</pre>
 */
public final class EditorTabCommands {

    public static final String CLOSE_UNMODIFIED = "editor.tab.closeUnmodified";
    public static final String COPY_PATH = "editor.tab.copyPath";
    public static final String COPY_RELATIVE_PATH = "editor.tab.copyRelativePath";
    public static final String RENAME_FILE = "editor.tab.renameFile";

    private EditorTabCommands() {
    }

    /** Registers into {@link Commands#global()}. Idempotent. */
    public static void register() {
        Commands.process().contribute(EditorTabCommands.class, EditorTabCommands::declare);
    }

    private static void declare(Commands registry) {
        registry.register(Command.of(CLOSE_UNMODIFIED, "Close Unmodified Tabs in Group")
                .menu(MenuId.EDITOR_TAB_CONTEXT, "1_close", 40)
                .run(context -> {
                    DockTab tab = DockTab.of(context);
                    Workbench workbench = context.data().get(Workbench.WORKBENCH);
                    if (tab == null || workbench == null) return;
                    for (DockPanelRef panel : tab.group().leaf().panels().toArray(new DockPanelRef[0])) {
                        if (!isModified(workbench, panel)) tab.area().closePanel(tab.group().leaf(), panel);
                    }
                })
                .enabledWhen(context -> DockTab.of(context) != null));

        registry.register(Command.of(COPY_PATH, "Copy Path")
                .menu(MenuId.EDITOR_TAB_CONTEXT, "2_copy", 10)
                .menu(MenuId.FILE_ROW_CONTEXT, "1_copy", 20)
                .menu(MenuId.EDITOR_COPY_SPECIAL.at("1_path", 10).shownWhen(EditorTabCommands::hasFile))
                .run(EditorTabCommands::copyPath)
                .enabledWhen(context -> hasFile(context) || diskPath(context) != null));

        registry.register(Command.of(COPY_RELATIVE_PATH, "Copy Relative Path")
                .menu(MenuId.EDITOR_TAB_CONTEXT, "2_copy", 20)
                .menu(MenuId.FILE_ROW_CONTEXT, "1_copy", 30)
                .menu(MenuId.EDITOR_COPY_SPECIAL.at("1_path", 20).shownWhen(EditorTabCommands::hasFile))
                .run(context -> ExplorerCommands.copyPath(fileOf(context), true))
                .enabledWhen(EditorTabCommands::hasFile));

        registry.register(Command.of(RENAME_FILE, "Rename File…")
                .icon(ActionIcons.RENAME)
                .menu(MenuId.EDITOR_TAB_CONTEXT, "5_file", 10)
                .run(context -> {
                    CgPath path = fileOf(context);
                    Workbench workbench = context.data().get(Workbench.WORKBENCH);
                    if (path == null || workbench == null) return;
                    // THE TAB FOLLOWS: a renamed document moves its tab in place. @see DocumentTabs#followDocuments
                    InputDialog.ask(UIElement.sourceOf(context), "Rename File", "Name", path.name(), "Rename", name -> {
                        if (!name.equals(path.name()) && ProjectFileTree.isWellFormedName(name)) {
                            workbench.files().rename(Resource.of(path), Resource.of(path.parent().resolve(name)), false);
                        }
                    });
                })
                .enabledWhen(EditorTabCommands::hasFile));
    }

    /** Whether {@link #fileOf} answers one: what a row about the file in an editor's right-click menu is shown for. */
    /** The project's spelling for its own file, the disk's for one outside it. */
    private static void copyPath(CommandContext context) {
        CgPath project = fileOf(context);
        if (project != null) {
            ExplorerCommands.copyPath(project, false);
            return;
        }
        Path disk = diskPath(context);
        if (disk == null) return;
        UiClipboard.process().setText(disk.toString());
        Notifications.show(Notification.info("Copied").withDetail(disk.toString()));
    }

    @Nullable
    private static Path diskPath(CommandContext context) {
        Workbench workbench = context.data().get(Workbench.WORKBENCH);
        Resource resource = resourceOf(context);
        return resource == null || workbench == null ? null : workbench.workspace().diskPath(resource);
    }

    public static boolean hasFile(CommandContext context) {
        return fileOf(context) != null;
    }

    /** The project file in the tab a command is about, or null for anything that is not one. @see DockTab#of */
    @Nullable
    public static CgPath fileOf(CommandContext context) {
        Resource resource = resourceOf(context);
        return resource == null ? null : resource.asPath();
    }

    /** The file a menu was opened on, else the one in the tab. */
    @Nullable
    private static Resource resourceOf(CommandContext context) {
        Resource pressed = context.data().get(Workbench.MENU_FILE);
        if (pressed != null) return pressed;
        DockTab tab = DockTab.of(context);
        return tab == null ? null : DocumentTabs.viewedResource(tab.panel());
    }

    /** Whether the document behind {@code panel} holds edits not yet written. */
    private static boolean isModified(Workbench workbench, DockPanelRef panel) {
        Resource resource = DocumentTabs.viewedResource(panel);
        EditorService.Tab tab = resource == null ? null : workbench.editors().tabFor(EditorInput.of(resource));
        return tab != null && tab.state() == DocumentState.DIRTY;
    }
}
