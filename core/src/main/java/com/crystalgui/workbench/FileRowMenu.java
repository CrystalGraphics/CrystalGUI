package com.crystalgui.workbench;

import com.crystalgui.core.command.Command;
import com.crystalgui.core.command.CommandContext;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.command.MenuId;
import com.crystalgui.core.notify.Notification;
import com.crystalgui.core.notify.Notifications;
import com.crystalgui.fs.Resource;
import com.crystalgui.ui.service.TransferData;
import com.crystalgui.ui.service.TransferFiles;
import com.crystalgui.ui.service.UiClipboard;
import com.crystalgui.widget.overlay.ContextMenu;
import com.crystalgui.workbench.chrome.palette.QuickPick;

import java.nio.file.Path;
import java.util.function.Function;

import javax.annotation.Nullable;

/**
 * The right-click menu of a picker's file rows: Copy, the two Copy Paths and Open In. The picker stays open behind it.
 *
 * <pre>{@code
 * FileRowMenu.attach(pick, workbench, id -> files.get(id));   // null for a row that is no file
 * }</pre>
 *
 * A command is about the row's file through {@link Workbench#MENU_FILE}; one more row is a contribution to
 * {@link MenuId#FILE_ROW_CONTEXT}.
 */
public final class FileRowMenu {

    public static final String COPY = "fileRow.copy";

    private FileRowMenu() {
    }

    public static void attach(QuickPick pick, Workbench workbench, Function<String, Resource> files) {
        Resource[] pressed = {null};
        // The list's own Copy menu would take the press first
        pick.resultList().suppressDefaultContextMenu();
        pick.setData(key -> key == Workbench.MENU_FILE ? pressed[0] : key == Workbench.WORKBENCH ? workbench : null);
        ContextMenu.attach(pick, Commands.process(), on -> {
            String id = pick.idAt(on);
            pressed[0] = id == null ? null : files.apply(id);
            return pressed[0] == null ? null : ContextMenu.of(MenuId.FILE_ROW_CONTEXT);
        });
    }

    public static void register() {
        Commands.process().contribute(FileRowMenu.class, registry -> registry.register(Command.of(COPY, "Copy")
                .menu(MenuId.FILE_ROW_CONTEXT, "1_copy", 10)
                .run(context -> {
                    Path path = diskPath(context);
                    if (path == null) return;
                    UiClipboard.process().put(TransferData.of(TransferFiles.copied(path)));
                    Notifications.show(Notification.info("Copied").withDetail(path.toString()));
                })
                .enabledWhen(context -> diskPath(context) != null)));
    }

    @Nullable
    private static Path diskPath(CommandContext context) {
        Resource file = context.data().get(Workbench.MENU_FILE);
        Workbench workbench = context.data().get(Workbench.WORKBENCH);
        return file == null || workbench == null ? null : workbench.workspace().diskPath(file);
    }
}
