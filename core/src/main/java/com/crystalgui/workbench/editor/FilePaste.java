package com.crystalgui.workbench.editor;

import com.crystalgui.core.notify.Notification;
import com.crystalgui.core.notify.Notifications;
import com.crystalgui.document.DraggedResources;
import com.crystalgui.ui.event.PasteEvent;
import com.crystalgui.ui.service.TransferFiles;
import com.crystalgui.ui.service.TransferProvider;
import com.crystalgui.widget.texteditor.TextEditor;
import com.crystalgui.workbench.LocalFiles;
import com.crystalgui.workbench.Workbench;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Pasting a file copied in another program opens it, as dropping it does. Attached after the pastes that copy it into
 * the project, whose offer comes first.
 */
final class FilePaste {

    private FilePaste() {
    }

    static void attach(TextEditor editor, Workbench workbench) {
        editor.events.getGroup(PasteEvent.class).connect(event -> {
            // The project's own files copied in its tree paste as their paths
            if (!event.has(TransferFiles.class) || event.has(DraggedResources.class)) return;
            event.offer(TransferProvider.of(TransferFiles.class, "Open", files -> {
                for (Path file : files.files()) {
                    if (Files.isRegularFile(file)) workbench.open(LocalFiles.resource(file));
                    else Notifications.show(Notification.warning("Only files can be opened").withDetail(file.toString()));
                }
            }));
        });
    }
}
