package com.crystalgui.workbench.editor;

import com.crystalgui.fs.CgPath;
import com.crystalgui.ui.event.PasteEvent;
import com.crystalgui.ui.service.TransferFiles;
import com.crystalgui.ui.service.TransferPicture;
import com.crystalgui.ui.service.TransferProvider;
import com.crystalgui.widget.texteditor.TextEditor;
import com.crystalgui.workbench.ProjectImport;
import com.crystalgui.workbench.WorkbenchContext;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Pasting files or a picture into a Markdown file: they are saved beside it and linked, as VS Code does. Text on the
 * clipboard is pasted as text, since a spreadsheet's copy carries a picture of its cells too.
 */
final class MarkdownPaste {

    private static final Set<String> PICTURES = Set.of("png", "jpg", "jpeg", "gif", "webp", "svg", "bmp");

    private MarkdownPaste() {
    }

    static void attach(TextEditor editor, WorkbenchContext workbench, CgPath file) {
        CgPath folder = file.parent();
        if (folder == null) return;
        editor.events.getGroup(PasteEvent.class).connect(event -> {
            if (event.has(String.class) || editor.isReadOnly()) return;
            if (event.has(TransferFiles.class)) {
                event.offer(TransferProvider.of(TransferFiles.class, "Copy and link", files ->
                        ProjectImport.files(workbench, files.files(), folder, added -> editor.pasteAtCaret(links(added)))));
            } else if (event.has(TransferPicture.class)) {
                event.offer(TransferProvider.of(TransferPicture.class, "Save and link", picture ->
                        ProjectImport.picture(workbench, picture, folder, path -> editor.pasteAtCaret(links(List.of(path))))));
            }
        });
    }

    /** A link to each, a picture's shown in place. */
    static String links(List<CgPath> paths) {
        StringBuilder links = new StringBuilder();
        for (CgPath path : paths) {
            String name = path.name();
            int dot = name.lastIndexOf('.');
            boolean picture = dot > 0 && PICTURES.contains(name.substring(dot + 1).toLowerCase(Locale.ROOT));
            if (links.length() > 0) links.append('\n');
            if (picture) links.append('!');
            // Angle brackets carry a name with spaces or brackets in it
            String address = name.indexOf(' ') < 0 && name.indexOf('(') < 0 && name.indexOf(')') < 0 ? name : "<" + name + ">";
            links.append('[').append(dot > 0 ? name.substring(0, dot) : name).append("](").append(address).append(')');
        }
        return links.toString();
    }
}
