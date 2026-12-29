package com.crystalgui.workbench.app;

import javax.annotation.Nullable;

import com.crystalgraphics.platform.CgFileDialog;
import com.crystalgraphics.serialization.CgPlainOps;
import com.crystalgui.core.command.ActionIcons;
import com.crystalgui.core.command.Command;
import com.crystalgui.core.command.CommandContext;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.command.MenuId;
import com.crystalgui.core.notify.Notification;
import com.crystalgui.core.notify.Notifications;
import com.crystalgui.document.Document;
import com.crystalgui.ui.box.Box;
import com.crystalgui.core.data.ClipboardActions;
import com.crystalgui.ui.data.UiDataKeys;
import com.crystalgui.ui.service.TransferFiles;
import com.crystalgui.workbench.LinkedFiles;
import com.crystalgui.ui.service.LinkedPicture;
import com.crystalgui.ui.service.UiClipboard;
import com.crystalgui.ui.service.UiFileDialog;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.workbench.Workbench;
import com.crystalgui.workbench.chrome.palette.CommandPalette;
import com.crystalgui.workbench.editor.FilePaste;

/**
 * <b>What every workbench application offers</b> - saving the active file, and saving or restoring the
 * pane arrangement.
 *
 * <p>Registered once by {@link WorkbenchApplication}, so any product built on it has Save without
 * declaring anything. Each resolves its subject from the data context rather than from a captured
 * object, which is what lets two applications on one desktop each save their own.</p>
 *
 * <ul>
 *   <li>{@code workbench.saveFile} - {@code Mod+S}</li>
 *   <li>{@code workbench.openFile} - the system's open dialog, where there is one</li>
 *   <li>{@code workbench.saveLayout} - {@code Mod+Shift+S}</li>
 *   <li>{@code workbench.restoreLayout}</li>
 *   <li>{@code workbench.openPasted} - {@code Mod+V} where nothing pastes: opens the files on the clipboard</li>
 * </ul>
 *
 * <h3>Commands rather than key handling</h3>
 *
 * <p>As commands they are rebindable, they appear in the palette with their accelerators, and they grey
 * out when they do not apply - none of which a scan-code switch can offer.</p>
 *
 * <h3>{@code Mod+S} is the FILE</h3>
 *
 * <p>The layout had it first, back when there were no files behind the editor. Once there were,
 * {@code Mod+S} had exactly one obvious meaning and it was not "serialise the pane arrangement": a key
 * that writes the wrong thing is worse than one that does nothing.</p>
 *
 * <h3>The {@code workbench.} prefix, deliberately</h3>
 *
 * <p>Not {@code editor.}, which the text editor's own actions own. Two command sets sharing a namespace
 * collide on the first name they both want, and ids are what every binding and user remapping refers
 * to.</p>
 */
public final class WorkbenchApplicationCommands {

    public static final String SAVE_FILE = "workbench.saveFile";
    public static final String OPEN_FILE = "workbench.openFile";
    public static final String SAVE_LAYOUT = "workbench.saveLayout";
    public static final String RESTORE_LAYOUT = "workbench.restoreLayout";
    public static final String OPEN_PASTED = "workbench.openPasted";

    private WorkbenchApplicationCommands() {
    }

    /**
     * Registers them. Global — nothing is captured.
     *
     * <p>They used to hold an application <em>and</em> a window, so they could not be registered once:
     * the second application would have driven the first. Both come from the data context now —
     * {@link WorkbenchApplication#APPLICATION} and {@link CommandPalette#SURFACE} — which answer with
     * the ones the <b>focused</b> element is in. Two applications on one desktop therefore save the
     * right layout each, which the captured version could not have done at all.</p>
     */
    public static void register() {
        Commands.process().contribute(WorkbenchApplicationCommands.class,
                WorkbenchApplicationCommands::declare);
    }

    private static void declare(Commands registry) {
        registry.register(Command.of(SAVE_FILE, "Save File")
                .icon(ActionIcons.SAVE)
                .binding("Mod+S")
                .menu(MenuId.MAIN_FILE, "3_save", 10)
                .run(context -> applicationFor(context).workbench().saveActiveFile())
                // Greyed when the active tab has nothing to write: a panel, a diff, a library class
                .enabledWhen(context -> {
                    WorkbenchApplication application = applicationFor(context);
                    if (application == null) return false;
                    Document active = application.workbench().activeDocument();
                    return active != null && !application.workbench().workspace().isReadOnly(active.resource());
                }));

        registry.register(Command.of(OPEN_FILE, "Open File\u2026")
                .menu(MenuId.MAIN_FILE, "2_open", 20)
                .run(context -> {
                    Workbench workbench = applicationFor(context).workbench();
                    UiFileDialog.show(CgFileDialog.files(),
                            chosen -> FilePaste.open(workbench, new TransferFiles(chosen, false)));
                })
                .enabledWhen(context -> applicationFor(context) != null && CgFileDialog.isAvailable()));

        // Where nothing under focus pastes: a preview, an empty editor area
        registry.register(Command.of(OPEN_PASTED, "Open Copied Files")
                .binding("Mod+V")
                .run(context -> {
                    Workbench workbench = applicationFor(context).workbench();
                    UiClipboard.process().read(TransferFiles.class).then(files -> {
                        if (files != null) {
                            FilePaste.open(workbench, files);
                            return;
                        }
                        // A copied picture's address opens as the file it downloads to
                        UiClipboard.process().read(String.class).then(text -> {
                            if (LinkedPicture.is(text)) LinkedFiles.fetch(text, got -> FilePaste.open(workbench, got));
                        });
                    });
                })
                .enabledWhen(context -> {
                    ClipboardActions pasting = context.data().get(UiDataKeys.CLIPBOARD);
                    return applicationFor(context) != null && (pasting == null || !pasting.canPaste());
                }));

        registry.register(Command.of(SAVE_LAYOUT, "Save Window Layout")
                .binding("Mod+Shift+S")
                .menu(MenuId.MAIN_WINDOW, "3_layout", 10)
                .run(context -> {
                    UIDocument surface = context.data().get(CommandPalette.SURFACE);
                    Box box = surface == null ? null : surface.box();
                    if (box == null) return;
                    applicationFor(context).saveLayout(CgPlainOps.INSTANCE,
                            (int) box.width(), (int) box.height());
                })
                .enabledWhen(context -> applicationFor(context) != null
                        && context.data().get(CommandPalette.SURFACE) != null));

        registry.register(Command.of(RESTORE_LAYOUT, "Restore Window Layout")
                .binding("Mod+O")
                .menu(MenuId.MAIN_WINDOW, "3_layout", 20)
                .run(context -> {
                    // THE REPORT IS THE COMMAND'S, not the application's. `restoreLayout` answers a
                    // boolean because "there is nothing saved yet" and "the blob was refused" are both
                    // ordinary outcomes; only a user who just pressed the key needs telling.
                    if (!applicationFor(context).restoreLayout(CgPlainOps.INSTANCE)) {
                        Notifications.show(Notification.info("No saved layout")
                                .withDetail("nothing to restore yet"));
                    }
                })
                .enabledWhen(context -> applicationFor(context) != null));
    }

    @Nullable
    private static WorkbenchApplication applicationFor(CommandContext context) {
        return context.data().get(WorkbenchApplication.APPLICATION);
    }
}
