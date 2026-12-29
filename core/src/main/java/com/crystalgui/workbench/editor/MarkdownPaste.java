package com.crystalgui.workbench.editor;

import com.crystalgui.fs.Resource;
import com.crystalgui.document.DraggedResources;
import java.util.stream.Collectors;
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
import com.crystalgui.workbench.LinkedFiles;
import com.crystalgui.workbench.LocalFiles;
import com.crystalgui.workbench.ProjectImport;
import com.crystalgui.workbench.WorkbenchContext;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pasting into a Markdown file, as VS Code does: formatted text and table cells arrive as Markdown, a URL pasted over
 * a selection links it, and files and pictures are saved beside the file and linked. Text comes before a picture,
 * since a spreadsheet's copy carries a picture of its cells too. Inside a code fence everything is text.
 *
 * <p>A file outside the project has its pictures and files saved beside it on this computer.</p>
 */
final class MarkdownPaste {

    private static final Set<String> PICTURES = Set.of("png", "jpg", "jpeg", "gif", "webp", "svg", "bmp");

    private MarkdownPaste() {
    }

    /** A copy of code, which is text to Markdown however it is coloured. */
    private static final String CODE_MARK = "data-cg-code";

    private static final Pattern URL = Pattern.compile("(?:https?|ftp)://\\S+|mailto:\\S+");
    private static final Pattern FENCE = Pattern.compile("(?m)^ {0,3}(```|~~~)");

    static void attach(TextEditor editor, WorkbenchContext workbench, Resource file) {
        CgPath folder = file.isProject() ? file.asPath().parent() : null;
        Path outside = LocalFiles.SCHEME.equals(file.scheme()) ? LocalFiles.file(file).getParent() : null;
        if (folder == null && outside == null) return;
        // Copy these into the file's folder and link them there
        Consumer<List<Path>> bring = files -> {
            if (outside != null) ProjectImport.onDisk(files, outside, names -> editor.pasteAtCaret(named(names)));
            else ProjectImport.files(workbench, files, folder, added -> editor.pasteAtCaret(links(added)));
        };
        editor.events.getGroup(PasteEvent.class).connect(event -> {
            if (editor.isReadOnly() || fenced(editor)) return;
            // A file of a project, dragged here from its tree: linked from where this one is, never copied
            if (event.has(DraggedResources.class)) {
                if (folder == null) return;
                event.offer(TransferProvider.of(DraggedResources.class, "Link", dragged ->
                        editor.pasteAtCaret(links(dragged.resources(), folder))));
                return;
            }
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
                event.offerForPictureLink("Download and link",
                        link -> LinkedFiles.fetch(link, files -> bring.accept(files.files())));
                if (!editor.hasSelection()) return;
                String selected = editor.selectionOrTouchedLines();
                event.offer(TransferProvider.of(String.class, "Paste as link", text ->
                        editor.pasteAtCaret(linked(selected, text))));
                return;
            }
            if (event.has(TransferFiles.class)) {
                event.offer(TransferProvider.of(TransferFiles.class, "Copy and link", files -> bring.accept(files.files())));
            } else if (event.has(TransferPicture.class)) {
                event.offer(TransferProvider.of(TransferPicture.class, "Save and link", picture -> {
                    if (outside != null) {
                        ProjectImport.onDisk(picture, outside, name -> editor.pasteAtCaret(named(List.of(name))));
                    } else {
                        ProjectImport.picture(workbench, picture, folder, path -> editor.pasteAtCaret(links(List.of(path))));
                    }
                }));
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

    /** {@link #links} to resources wherever they are, as addresses from {@code folder}. */
    static String links(List<Resource> resources, CgPath folder) {
        StringBuilder links = new StringBuilder();
        for (Resource resource : resources) {
            if (links.length() > 0) links.append('\n');
            links.append(link(resource.name(), address(folder, resource)));
        }
        return links.toString();
    }

    /** How a file of {@code folder} refers to {@code resource}. */
    static String address(CgPath folder, Resource resource) {
        return resource.isProject() ? relative(folder, resource.asPath()) : resource.toString();
    }

    private static String relative(CgPath folder, CgPath file) {
        if (!folder.project().equals(file.project())) return file.toString();
        String[] from = folder.path().isEmpty() ? new String[0] : folder.path().split("/");
        String[] to = file.path().split("/");
        int shared = 0;
        while (shared < from.length && shared < to.length - 1 && from[shared].equals(to[shared])) shared++;
        StringBuilder path = new StringBuilder();
        for (int up = shared; up < from.length; up++) path.append("../");
        for (int down = shared; down < to.length; down++) path.append(to[down]).append(down < to.length - 1 ? "/" : "");
        return path.toString();
    }

    /** A link to each, a picture's shown in place. */
    static String links(List<CgPath> paths) {
        return named(paths.stream().map(CgPath::name).collect(Collectors.toList()));
    }

    /** {@link #links} to files of the Markdown file's own folder. */
    private static String named(List<String> names) {
        return names.stream().map(name -> link(name, name)).collect(Collectors.joining("\n"));
    }

    private static String link(String name, String address) {
        int dot = name.lastIndexOf('.');
        boolean picture = dot > 0 && PICTURES.contains(name.substring(dot + 1).toLowerCase(Locale.ROOT));
        // Angle brackets carry a name with spaces or brackets in it
        if (address.indexOf(' ') >= 0 || address.indexOf('(') >= 0 || address.indexOf(')') >= 0) address = "<" + address + ">";
        return (picture ? "![" : "[") + (dot > 0 ? name.substring(0, dot) : name) + "](" + address + ")";
    }

}
