package com.crystalgui.workbench.search;

import com.crystalgraphics.job.reply.CgReply;
import com.crystalgui.core.dispose.Disposable;
import com.crystalgui.document.Document;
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
import com.crystalgui.workbench.WorkbenchContext;
import com.crystalgui.workbench.extension.WorkbenchExtension;
import com.crystalgui.workbench.toolwindow.ToolWindowKind;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** Contributes Find in Files over the workbench's project. */
public final class FindExtension implements WorkbenchExtension {

    public static final String ID = "crystalgui:find";

    public static final String TYPE = "find";

    public static final String SHOW = "workbench.findInFiles";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public Disposable activate(WorkbenchContext workbench) {
        FindPanel panel = new FindPanel();
        panel.bind(new ContentSearch(source(workbench)));
        panel.onMatchChosen.connect(row -> open(workbench, row));
        return workbench.registerToolWindow(
                ToolWindowKind.of(TYPE, "Find")
                        .icon("crystalgui:actions/search")
                        .region(DockRegion.SIDEBAR)
                        .view(panel)
                        .toggle(SHOW, "Ctrl+Shift+F"))::dispose;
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
