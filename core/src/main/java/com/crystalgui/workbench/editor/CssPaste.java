package com.crystalgui.workbench.editor;

import com.crystalgui.document.DraggedResources;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;
import com.crystalgui.ui.event.PasteEvent;
import com.crystalgui.ui.service.TransferFiles;
import com.crystalgui.ui.service.TransferPicture;
import com.crystalgui.ui.service.TransferProvider;
import com.crystalgui.workbench.LinkedFiles;
import com.crystalgui.workbench.ProjectImport;
import com.crystalgui.widget.texteditor.TextEditor;
import com.crystalgui.workbench.WorkbenchContext;

import java.util.List;
import java.util.stream.Collectors;

/**
 * A file dropped or pasted into a style sheet, written as a {@code url()} from the sheet's folder. One that is not
 * in the project yet is copied in first.
 */
final class CssPaste {

    private CssPaste() {
    }

    static void attach(TextEditor editor, WorkbenchContext workbench, CgPath file) {
        CgPath folder = file.parent();
        if (folder == null) return;
        editor.events.getGroup(PasteEvent.class).connect(event -> {
            if (editor.isReadOnly()) return;
            if (event.has(String.class)) {
                event.offerForPictureLink("Download and use as url()", link -> LinkedFiles.fetch(link, files ->
                        ProjectImport.files(workbench, files.files(), folder,
                                added -> editor.pasteAtCaret(urls(resources(added), folder)))));
            }
            if (event.has(DraggedResources.class)) {
                event.offer(TransferProvider.of(DraggedResources.class, "Use as url()", dragged ->
                        editor.pasteAtCaret(urls(dragged.resources(), folder))));
            } else if (event.has(TransferFiles.class)) {
                event.offer(TransferProvider.of(TransferFiles.class, "Copy and use as url()", files ->
                        ProjectImport.files(workbench, files.files(), folder,
                                added -> editor.pasteAtCaret(urls(resources(added), folder)))));
            } else if (event.has(TransferPicture.class) && !event.has(String.class)) {
                event.offer(TransferProvider.of(TransferPicture.class, "Save and use as url()", picture ->
                        ProjectImport.picture(workbench, picture, folder,
                                path -> editor.pasteAtCaret(urls(resources(List.of(path)), folder)))));
            }
        });
    }

    /** Comma-separated, as a property with several images takes them. */
    static String urls(List<Resource> resources, CgPath folder) {
        return resources.stream().map(resource -> "url(\"" + MarkdownPaste.address(folder, resource) + "\")")
                .collect(Collectors.joining(", "));
    }

    private static List<Resource> resources(List<CgPath> paths) {
        return paths.stream().map(Resource::of).collect(Collectors.toList());
    }
}
