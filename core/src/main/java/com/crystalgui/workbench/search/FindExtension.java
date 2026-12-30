package com.crystalgui.workbench.search;

import com.crystalgraphics.job.reply.CgReply;
import com.crystalgui.core.dispose.Disposable;
import com.crystalgui.core.command.Command;
import com.crystalgui.core.command.Commands;
import com.crystalgui.document.Document;
import com.crystalgui.document.DocumentReference;
import com.crystalgui.document.TextDocumentModel;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.protocol.FsMessages.TreeEntry;
import com.crystalgui.text.Rope;
import com.crystalgui.text.TextPoint;
import com.crystalgui.workbench.region.DockRegion;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.widget.texteditor.TextEditor;
import com.crystalgui.workbench.EditorOpenOptions;
import com.crystalgui.workbench.Workbench;
import com.crystalgui.workbench.WorkbenchContext;
import com.crystalgui.workbench.extension.WorkbenchExtension;
import com.crystalgui.workbench.toolwindow.ToolWindowKind;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Contributes Find in Files over the workbench's project. Ctrl+Shift+F finds and Ctrl+Shift+R replaces, each starting
 * from the editor's selection; Alt+F3 and Alt+Shift+F3 go to the next and previous match from anywhere.
 */
public final class FindExtension implements WorkbenchExtension {

    public static final String ID = "crystalgui:find";

    public static final String TYPE = "find";

    public static final String SHOW = "workbench.findInFiles";
    public static final String SHOW_REPLACE = "workbench.replaceInFiles";
    public static final String NEXT = "workbench.nextFileMatch";
    public static final String PREVIOUS = "workbench.previousFileMatch";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public Disposable activate(WorkbenchContext workbench) {
        FindPanel panel = new FindPanel();
        panel.bind(new ContentSearch(source(workbench)));
        ContentReplace replace = new ContentReplace(target(workbench));
        panel.bind(replace);
        panel.onMatchChosen.connect(row -> open(workbench, row));
        // Before the tool window, which would register a plain reveal under this id
        command(SHOW, "Find in Files", "Ctrl+Shift+F", shown -> show(shown, false));
        command(SHOW_REPLACE, "Replace in Files", "Ctrl+Shift+R", shown -> show(shown, true));
        command(NEXT, "Next Match in Files", "Alt+F3", shown -> step(shown, 1));
        command(PREVIOUS, "Previous Match in Files", "Alt+Shift+F3", shown -> step(shown, -1));
        Disposable window = workbench.registerToolWindow(
                ToolWindowKind.of(TYPE, "Find")
                        .icon("crystalgui:actions/search")
                        .region(DockRegion.SIDEBAR)
                        .view(panel)
                        .toggle(SHOW, "Ctrl+Shift+F"));
        return () -> {
            replace.release();
            window.dispose();
        };
    }

    private static void command(String id, String title, String key, Consumer<Workbench> run) {
        if (Commands.process().contains(id)) return;
        Commands.process().register(Command.of(id, title)
                .binding(key)
                .runWithData(data -> {
                    Workbench workbench = data.get(Workbench.WORKBENCH);
                    if (workbench != null) run.accept(workbench);
                })
                .enabledWhereData(data -> data.get(Workbench.WORKBENCH) != null));
    }

    /** Reveals the panel with the keyboard in the query, or in the replacement once there is a query. */
    private static void show(Workbench workbench, boolean replacing) {
        TextEditor editor = workbench.activeEditor();
        String selected = editor == null ? "" : editor.getSelectedText();
        if (!workbench.revealPanel(TYPE)) return;
        FindPanel panel = workbench.find("find-panel", FindPanel.class);
        if (panel == null) return;
        if (selected != null && !selected.isEmpty() && selected.indexOf('\n') < 0) panel.search(selected);
        if (replacing) panel.showReplace(true);
        UIDocument document = workbench.document();
        if (document == null) return;
        boolean toReplacement = replacing && !panel.queryField().getText().isEmpty();
        document.focus().requestFocus(toReplacement ? panel.replaceField() : panel.queryField());
    }

    private static void step(Workbench workbench, int by) {
        FindPanel panel = workbench.find("find-panel", FindPanel.class);
        if (panel != null) panel.step(by);
    }

    private static ContentReplace.Target target(WorkbenchContext workbench) {
        return new ContentReplace.Target() {
            @Override
            public CgReply<DocumentReference> open(String path) {
                String project = project(workbench);
                return workbench.documents().open(Resource.of(CgPath.of(project, path)));
            }

            @Override
            public CgReply<Void> save(Document document) {
                return workbench.documents().save(document);
            }
        };
    }

    private static void open(WorkbenchContext workbench, FindPanel.Row row) {
        String project = project(workbench);
        if (project == null) return;
        TextPoint at = new TextPoint(row.match().line(), 0);
        workbench.open(Resource.of(CgPath.of(project, row.path())), EditorOpenOptions.DEFAULT.then(() -> {
            TextEditor editor = workbench.activeEditor();
            if (editor == null) return;
            editor.revealAt(at);
            int length = editor.buffer().length();
            editor.setSelection(Math.min(row.match().offset(), length),
                    Math.min(row.match().offset() + row.match().length(), length));
            UIDocument window = workbench.document();
            if (window != null) window.focus().requestFocus(editor);
        }));
    }

    /** The project of the file in front, or the first there is. */
    @Nullable
    private static String project(WorkbenchContext workbench) {
        Resource active = workbench.activeResource();
        CgPath file = active == null ? null : active.asPath();
        String found = null;
        for (CgPath root : workbench.projects().roots()) {
            if (found == null || file != null && root.project().equals(file.project())) found = root.project();
        }
        return found;
    }

    private static ContentSearch.Source source(WorkbenchContext workbench) {
        return new ContentSearch.Source() {
            private String project = "";

            @Override
            public CgReply<List<TreeEntry>> files() {
                String shown = project(workbench);
                if (shown == null) return CgReply.of(new ArrayList<>());
                project = shown;
                return workbench.workspace().follow(shown).map(copy -> copy.all());
            }

            @Nullable
            @Override
            public Rope open(String path) {
                Document open = workbench.documents().get(Resource.of(CgPath.of(project, path)));
                return open != null && open.model() instanceof TextDocumentModel text ? text.buffer().document() : null;
            }

            @Override
            public CgReply<byte[]> read(String path) {
                return workbench.workspace().read(Resource.of(CgPath.of(project, path))).map(content -> content.bytes());
            }
        };
    }
}
