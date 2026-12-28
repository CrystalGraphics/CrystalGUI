package com.crystalgui.workbench.editor;

import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.fs.CgPath;
import com.crystalgui.markdown.HtmlToMarkdown;
import com.crystalgui.ui.event.PasteEvent;
import com.crystalgui.ui.service.TransferFiles;
import com.crystalgui.ui.service.TransferHtml;
import com.crystalgui.ui.service.TransferPicture;
import com.crystalgui.ui.service.TransferProvider;
import com.crystalgui.ui.service.UiClipboard;
import com.crystalgui.widget.texteditor.TextEditor;
import com.crystalgui.workbench.ProjectImport;
import com.crystalgui.workbench.WorkbenchContext;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pasting into a Markdown file, as VS Code does: formatted text and table cells arrive as Markdown, a URL pasted over
 * a selection links it, and files and pictures are saved beside the file and linked. Text comes before a picture,
 * since a spreadsheet's copy carries a picture of its cells too. Inside a code fence everything is text.
 */
final class MarkdownPaste {

    private static final Set<String> PICTURES = Set.of("png", "jpg", "jpeg", "gif", "webp", "svg", "bmp");

    private MarkdownPaste() {
    }

    /** A copy of code, which is text to Markdown however it is coloured. */
    private static final String CODE_MARK = "data-cg-code";

    private static final Pattern URL = Pattern.compile("(?:https?|ftp)://\\S+|mailto:\\S+");
    private static final Pattern FENCE = Pattern.compile("(?m)^ {0,3}(```|~~~)");

    static void attach(TextEditor editor, WorkbenchContext workbench, CgPath file) {
        CgPath folder = file.parent();
        if (folder == null) return;
        editor.events.getGroup(PasteEvent.class).connect(event -> {
            if (editor.isReadOnly() || fenced(editor)) return;
            if (event.has(TransferHtml.class)) {
                // A titled link over a selection links the selection, as its address alone would
                String selected = editor.hasSelection() && event.has(String.class) ? editor.selectionOrTouchedLines() : null;
                event.offer(TransferProvider.of(TransferHtml.class, "Paste as Markdown", html -> {
                    if (selected == null) formatted(editor, html);
                    else UiClipboard.process().read(String.class).then(text -> {
                        String link = text == null ? null : linked(selected, text);
                        if (link == null || link.equals(text)) formatted(editor, html);
                        else editor.pasteAtCaret(link);
                    });
                }));
                return;
            }
            if (event.has(String.class)) {
                if (!editor.hasSelection()) return;
                String selected = editor.selectionOrTouchedLines();
                event.offer(TransferProvider.of(String.class, "Paste as link", text ->
                        editor.pasteAtCaret(linked(selected, text))));
                return;
            }
            if (event.has(TransferFiles.class)) {
                event.offer(TransferProvider.of(TransferFiles.class, "Copy and link", files ->
                        ProjectImport.files(workbench, files.files(), folder, added -> editor.pasteAtCaret(links(added)))));
            } else if (event.has(TransferPicture.class)) {
                event.offer(TransferProvider.of(TransferPicture.class, "Save and link", picture ->
                        ProjectImport.picture(workbench, picture, folder, path -> editor.pasteAtCaret(links(List.of(path))))));
            }
        });
    }

    private static void formatted(TextEditor editor, TransferHtml html) {
        if (html.html().contains(CODE_MARK)) {
            plain(editor);
            return;
        }
        JobScheduler.shared()
                .job(CgJobKey.of(new Object(), "markdown"), CgJobLane.INTERACTIVE, context -> HtmlToMarkdown.of(html.html()))
                .onDone(markdown -> {
                    // Markup with nothing to show, such as a lone picture carried inside it
                    if (markdown.isBlank()) plain(editor);
                    else editor.pasteAtCaret(markdown);
                })
                .submit();
    }

    private static void plain(TextEditor editor) {
        UiClipboard.process().read(String.class).then(text -> {
            if (text != null) editor.pasteAtCaret(text);
        });
    }

    /** Whether the caret is between a code fence and its close. */
    private static boolean fenced(TextEditor editor) {
        Matcher fence = FENCE.matcher(editor.getText().substring(0, editor.getCaret()));
        boolean inside = false;
        while (fence.find()) inside = !inside;
        return inside;
    }

    /** {@code pasted} over {@code selected}: a link where it is an address and the selection is a line of words. */
    static String linked(String selected, String pasted) {
        String address = pasted.trim();
        if (selected.isBlank() || selected.indexOf('\n') >= 0 || !URL.matcher(address).matches()
                || URL.matcher(selected.trim()).matches()) {
            return pasted;
        }
        if (address.indexOf('(') >= 0 || address.indexOf(')') >= 0) address = "<" + address + ">";
        return "[" + selected.replace("[", "\\[").replace("]", "\\]") + "](" + address + ")";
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
