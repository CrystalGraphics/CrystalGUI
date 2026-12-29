package com.crystalgui.workbench;

import com.crystalgui.fs.Resource;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.crystalgraphics.net.CgInMemoryTransport;
import com.crystalgraphics.net.protocol.CgProtocolConnection;
import com.crystalgraphics.net.protocol.CgProtocols;
import com.crystalgraphics.serialization.CgPlainOps;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.fs.project.ProjectRegistry;
import com.crystalgui.fs.project.WorkspaceProject;
import com.crystalgui.fs.provider.InMemoryFileSystem;
import com.crystalgui.fs.server.FileLane;
import com.crystalgui.fs.server.ProjectManager;
import com.crystalgui.fs.server.WorkspaceActor;
import com.crystalgui.fs.server.WorkspaceBinding;
import com.crystalgui.fs.server.WorkspacePermission;
import com.crystalgui.fs.server.WorkspaceService;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.text.Change;
import com.crystalgui.text.ChangeSet;
import com.crystalgui.text.syntax.SyntaxToken;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.texteditor.TextEditor;
import com.crystalgui.widget.texteditor.part.ColorSwatches;

/** A {@code var()} in an open sheet shows the colour its variable has, wherever the project or the theme sets it. */
public class SheetVariablesTest extends UiDocumentTestBase {

    private static final String PROJECT = "scratch";
    private static final CgPath FILE = CgPath.of(PROJECT, "ui/panel.css");
    private static final String PANEL = ":root { --own: #ff0000; --chain: var(--own); }\n"
            + "a { color: var(--own); }\nb { color: var(--chain); }\nc { color: var(--gold); }\nd { color: var(--soft); }\n"
            + "e { color: var(--far); }\nf { color: var(--surface-overlay); }\ng { width: var(--missing); }\n"
            + "h { color: var(--missing, #00ffff); }\ni { color: var(--night); }";

    private static final CgPath PAGE = CgPath.of(PROJECT, "ui/page.html");
    private static final String PAGE_TEXT = "<style>\n:root { --own: #0000ff; }\na { color: var(--own); }\n</style>\n<p>hi</p>\n"
            + "<STYLE media=\"screen\"><![CDATA[\n:root { --second: #00ffff; }\nb { color: var(--second); }\nc { color: var(--gold); }\n]]></STYLE>\n";

    private Workbench workbench;
    private WorkspaceClient workspace;
    private CgInMemoryTransport<Object>[] link;
    private CgProtocolConnection<Object> serverEnd;
    private CgProtocolConnection<Object> clientEnd;

    @Before
    public void openWorkbench() {
        CgProtocols.resetForTesting();

        InMemoryFileSystem files = new InMemoryFileSystem()
                .seed(PROJECT + ":ui/panel.css", PANEL).seed(PROJECT + ":ui/page.html", PAGE_TEXT)
                .seed(PROJECT + ":ui/colors.css", ":root { --gold: #ffcc00; --soft: rgb(from var(--gold) r g b / 50%); }")
                .seed(PROJECT + ":other/colors.css", ":root { --gold: #0000ff; --far: #00ff00; }")
                .seed(PROJECT + ":ui/night.css", "@theme night;\ntheme { --gold: #111111; --night: #222222; }");
        WorkspaceService service = new WorkspaceService(
                new ProjectRegistry().register(() -> List.of(
                        new WorkspaceProject(PROJECT, "Scratch", Paths.get("/srv/scratch")))),
                files, WorkspacePermission.ALLOW_ALL);

        link = CgInMemoryTransport.pair();
        serverEnd = CgProtocols.open(link[0], CgPlainOps.INSTANCE, () -> { }, "host");
        clientEnd = CgProtocols.open(link[1], CgPlainOps.INSTANCE, () -> { }, null);
        new WorkspaceBinding<>(service, new ProjectManager(service, FileLane.inline()), WorkspaceActor.LOCAL, "host",
                CgPlainOps.INSTANCE).installOn(serverEnd);

        workspace = WorkspaceClient.of(clientEnd);
        workbench = new Workbench(workspace.project(PROJECT));
        UIElement root = new UIElement().layout(l -> l.width(1200).height(800));
        root.append(workbench);
        document.append(root);
        document.styleEngine().addStylesheet(StyleSheet.DEFAULT);
    }

    @After
    public void closeWorkbench() {
        if (workbench != null) workbench.dispose();
        if (clientEnd != null) clientEnd.close("test over");
        if (serverEnd != null) serverEnd.close("test over");
        CgProtocols.resetForTesting();
    }

    /** A frame, and one tick of the wire — the harness's own loop. */
    private void frameAndPump() {
        frame();
        link[0].deliver();
        link[1].deliver();
        serverEnd.tick();
        clientEnd.tick();
    }

    /** The colour on {@code row}, or 0 for none: once it is {@code wanted}, or after a wait no busy computer needs. */
    private int colorOn(TextEditor editor, int row, int wanted) throws InterruptedException {
        for (long end = System.nanoTime() + 20_000_000_000L; System.nanoTime() < end; ) {
            List<ColorSwatches.Swatch> on = editor.colorSwatches().on(row);
            if (!on.isEmpty() && on.get(0).argb() == wanted) break;
            frameAndPump();
            Thread.sleep(5);
        }
        List<ColorSwatches.Swatch> on = editor.colorSwatches().on(row);
        return on.isEmpty() ? 0 : on.get(0).argb();
    }

    private TextEditor open() {
        return open(FILE);
    }

    private TextEditor open(CgPath file) {
        workbench.open(Resource.of(file));
        for (int i = 0; i < 12; i++) frameAndPump();
        TextEditor editor = workbench.editorFor(file);
        assertNotNull(editor);
        // No grammar here: what the CSS one says of a call
        editor.setTokenizer((document, from, to) -> {
            List<SyntaxToken> tokens = new ArrayList<>();
            Matcher found = Pattern.compile("color: (var)").matcher(document.toString());
            while (found.find()) tokens.add(new SyntaxToken(found.start(1), found.end(1), "value.function"));
            return tokens;
        });
        return editor;
    }

    @Test
    public void theNearestDefinitionIsShown() throws InterruptedException {
        TextEditor editor = open();
        assertEquals("another sheet in its folder", 0xFFFFCC00, colorOn(editor, 3, 0xFFFFCC00));
        assertEquals("a sheet further off", 0xFF00FF00, colorOn(editor, 5, 0xFF00FF00));
        assertEquals("its own", 0xFFFF0000, colorOn(editor, 1, 0xFFFF0000));
        assertEquals("one made from its own", 0xFFFF0000, colorOn(editor, 2, 0xFFFF0000));
        assertEquals("one made from another", 0x80FFCC00, colorOn(editor, 4, 0x80FFCC00));
        assertEquals("the theme's has one", 1, editor.colorSwatches().on(6).size());
        assertEquals("a fallback", 0xFF00FFFF, colorOn(editor, 8, 0xFF00FFFF));
        assertEquals("nothing sets it", 0, editor.colorSwatches().on(7).size());
        assertEquals("a theme that isn't in force", 0, editor.colorSwatches().on(9).size());
    }

    /** A page has the variables of its own styles, then the project's sheets; no sheet has the page's. */
    @Test
    public void aPageSeesItsOwnStylesThenTheSheets() throws InterruptedException {
        TextEditor page = open(PAGE);
        assertEquals("its own", 0xFF0000FF, colorOn(page, 2, 0xFF0000FF));
        assertEquals("its second style's", 0xFF00FFFF, colorOn(page, 7, 0xFF00FFFF));
        assertEquals("a sheet's", 0xFFFFCC00, colorOn(page, 8, 0xFFFFCC00));
        assertEquals("the sheet keeps its own", 0xFFFF0000, colorOn(open(), 1, 0xFFFF0000));
    }

    @Test
    public void editingTheDefinitionMovesTheColor() throws InterruptedException {
        TextEditor editor = open();
        assertEquals(0xFFFF0000, colorOn(editor, 1, 0xFFFF0000));
        int at = PANEL.indexOf("#ff0000");
        editor.buffer().edit(ChangeSet.of(editor.buffer().length(), new Change(at, at + 7, "#00ff00")));
        assertEquals(0xFF00FF00, colorOn(editor, 1, 0xFF00FF00));
        assertEquals(0xFF00FF00, colorOn(editor, 2, 0xFF00FF00));
    }
}
