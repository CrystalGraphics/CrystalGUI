package com.crystalgui.app.uibuilder;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import org.joml.Vector2f;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.crystalgraphics.net.CgInMemoryTransport;
import com.crystalgraphics.net.protocol.CgProtocolConnection;
import com.crystalgraphics.net.protocol.CgProtocols;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgraphics.serialization.CgPlainOps;
import com.crystalgui.app.crystaleditor.CrystalEditor;
import com.crystalgui.app.uibuilder.canvas.UIBuilderView;
import com.crystalgui.app.uibuilder.panel.HierarchyToolWindow;
import com.crystalgui.core.data.Transform2D;
import com.crystalgraphics.storage.config.CgInMemoryConfigStorage;
import com.crystalgui.document.DocumentEditor;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.fs.project.ProjectRegistry;
import com.crystalgui.fs.project.WorkspaceProject;
import com.crystalgui.fs.provider.InMemoryFileSystem;
import com.crystalgui.fs.server.FileLane;
import com.crystalgui.fs.server.ProjectManager;
import com.crystalgui.fs.server.WorkspaceActor;
import com.crystalgui.fs.server.WorkspaceBinding;
import com.crystalgui.fs.server.WorkspaceService;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UIElementRegistry;
import com.crystalgui.widget.collection.tree.TreeView;
import com.crystalgui.widget.display.EmptyState;
import com.crystalgui.workbench.Workbench;
import com.crystalgui.workbench.WorkbenchSession;
import com.crystalgui.workbench.dock.DockGroup;
import com.crystalgui.workbench.dock.DockWindow;
import com.crystalgui.workbench.dock.drag.DockDropZone;
import com.crystalgui.workbench.dock.layout.DockLayout;
import com.crystalgui.workbench.dock.layout.DockLeaf;
import com.crystalgui.workbench.dock.layout.DockPanelRef;
import com.crystalgui.workbench.dock.panel.DockInput;
import com.crystalgui.workbench.extension.InspectorExtension;

/**
 * <b>The Hierarchy panel shows the tree of the {@code .cgui} in front.</b>
 *
 * <p>Written against the real path rather than by constructing a {@code HierarchyPanel} — which is why
 * three attempts at this missed, each fixing something true and none of it the cause. What a panel can
 * build was never the question; what it is told, and whether what it is told is current, was.</p>
 */
public class HierarchyPanelFollowsTheOpenDocumentTest extends UiDocumentTestBase {

    private static final String PROJECT = "scratch";
    private static final CgPath FILE = CgPath.parse(PROJECT + ":page.cgui");
    private static final CgPath OTHER = CgPath.parse(PROJECT + ":notes.md");

    private static final String SOURCE = "{\n"
            + "  \"cgui\": 1,\n"
            + "  \"root\": { \"kind\": \"element\", \"id\": \"root\",\n"
            + "    \"children\": [ { \"kind\": \"text\", \"id\": \"title\","
            + " \"state\": { \"text\": \"bao\" } } ] }\n"
            + "}\n";

    private Workbench workbench;
    private CgInMemoryTransport<Object>[] link;
    private CgProtocolConnection<Object> serverEnd;
    private CgProtocolConnection<Object> clientEnd;

    @Before
    public void openWorkbench() {
        CgProtocols.resetForTesting();
        UIElementRegistry.bootstrap();

        InMemoryFileSystem files = new InMemoryFileSystem()
                .seed(FILE.toString(), SOURCE)
                .seed(OTHER.toString(), "notes\n");
        WorkspaceService service = new WorkspaceService(
                new ProjectRegistry().register(() -> List.of(
                        new WorkspaceProject(PROJECT, "Scratch", Paths.get("/srv/scratch")))),
                files,
                (actor, project, path, operation) -> true);

        link = CgInMemoryTransport.pair();
        serverEnd = CgProtocols.open(link[0], CgPlainOps.INSTANCE, () -> { }, "host");
        clientEnd = CgProtocols.open(link[1], CgPlainOps.INSTANCE, () -> { }, null);
        new WorkspaceBinding<>(service, new ProjectManager(service, FileLane.inline()), WorkspaceActor.LOCAL, "host",
                CgPlainOps.INSTANCE).installOn(serverEnd);

        // THE PRODUCT'S OWN LIST, not just the builder's id: the panel came up empty in the running
        // editor while a minimal fixture passed, and the only difference left was what else is on.
        workbench = new Workbench(WorkspaceClient.of(clientEnd).project(PROJECT), CrystalEditor.EXTENSIONS);
        UIElement root = new UIElement().layout(l -> l.width(1200).height(800));
        root.append(workbench);
        document.append(root);
        document.styleEngine().addStylesheet(StyleSheet.DEFAULT);
        frame();
        // Neither is open on a fresh workspace; most of these read them already up
        assertFalse(workbench.isPanelOpen(UiBuilderContribution.HIERARCHY_PANEL));
        assertFalse(workbench.isPanelOpen(InspectorExtension.TYPE));
        workbench.revealPanelQuietly(UiBuilderContribution.HIERARCHY_PANEL);
        workbench.revealPanelQuietly(InspectorExtension.TYPE);
        frame();
    }

    @After
    public void closeWorkbench() {
        // THE WORKBENCH TOO, not just the wire. Its extensions register into process-wide registries --
        // the inspector's section set is one -- so a fixture that walks away leaves them registered and
        // the next test in the JVM counts them.
        workbench.dispose();
        CgProtocols.resetForTesting();
    }

    private void frameAndPump() {
        frame();
        link[0].deliver();
        link[1].deliver();
        serverEnd.tick();
        clientEnd.tick();
    }

    /** The panel the extension registered, found the way the dock holds it. */
    private HierarchyToolWindow panel() {
        return find(workbench);
    }

    private static HierarchyToolWindow find(UIElement from) {
        if (from instanceof HierarchyToolWindow found) return found;
        for (UIElement child : from.children()) {
            HierarchyToolWindow found = find(child);
            if (found != null) return found;
        }
        return null;
    }

    /** <b>The report.</b> Open a {@code .cgui} and the panel describes it. */
    /**
     * <b>Opening a .cgui brings up what edits it.</b> The Hierarchy and the Inspector are shown beside it, as a person
     * opening one from the Project panel wants them.
     */
    @Test
    public void openingACguiRevealsTheHierarchyAndTheInspector() {
        workbench.toolWindowManager().hidePanel(UiBuilderContribution.HIERARCHY_PANEL);
        workbench.toolWindowManager().hidePanel(InspectorExtension.TYPE);
        frameAndPump();

        workbench.open(Resource.of(FILE));
        for (int i = 0; i < 16; i++) frameAndPump();

        assertTrue(workbench.isPanelOpen(UiBuilderContribution.HIERARCHY_PANEL));
        assertTrue(workbench.isPanelOpen(InspectorExtension.TYPE));

        // SWITCHING TO IT AGAIN IS NOT OPENING IT: a tab already open brings nothing up.
        workbench.toolWindowManager().hidePanel(UiBuilderContribution.HIERARCHY_PANEL);
        workbench.toolWindowManager().hidePanel(InspectorExtension.TYPE);
        frameAndPump();
        workbench.open(Resource.of(OTHER));
        for (int i = 0; i < 16; i++) frameAndPump();
        workbench.open(Resource.of(FILE));
        for (int i = 0; i < 16; i++) frameAndPump();
        assertFalse(workbench.isPanelOpen(UiBuilderContribution.HIERARCHY_PANEL));
        assertFalse(workbench.isPanelOpen(InspectorExtension.TYPE));
    }

    @Test
    public void openingACguiFillsTheHierarchyPanel() {
        workbench.open(DockInput.of(workbench.refFor(FILE)));
        for (int i = 0; i < 16; i++) frameAndPump();

        HierarchyToolWindow window = panel();
        assertNotNull("the Hierarchy tool window was never built", window);
        assertNotNull("the panel is empty with a .cgui in front", window.hierarchy());
        assertTrue("and it has the document's own nodes in it",
                window.hierarchy().tree().visibleRows().size() >= 2);

        // AND SOMEWHERE TO DRAW THEM. Rows in the model with a zero-height tree is exactly what "the
        // panel is empty" looked like, and asserting only on visibleRows() could not tell the two apart:
        // the fill idiom was missing, so the tree laid out at nothing inside a panel of the right size.
        Box treeBox = window.hierarchy().tree().box();
        assertNotNull("the tree was never laid out", treeBox);
        assertTrue("the tree has no height, so its rows cannot be seen: " + treeBox.height(),
                treeBox.height() > 1f);
        assertTrue("...nor any width: " + treeBox.width(), treeBox.width() > 1f);
    }

    /**
     * <b>Away to another tab and back.</b>
     *
     * <p>The panel came up once and never again, and the cause was not in the panel at all:
     * {@code EditorService.active} was set in exactly one place — when a document is <b>opened</b> — so
     * clicking a tab, which is a selection rather than an open, never moved it. Everything derived from
     * the dock stayed right and everything asking the editor service kept naming the last file opened.
     * </p>
     */
    @Test
    public void theHierarchyComesBackAfterSwitchingTabs() {
        workbench.open(DockInput.of(workbench.refFor(FILE)));
        for (int i = 0; i < 16; i++) frameAndPump();
        assertNotNull("never came up at all", panel().hierarchy());

        workbench.open(DockInput.of(workbench.refFor(OTHER)));
        for (int i = 0; i < 12; i++) frameAndPump();
        assertNull("a text file is not a builder", panel().hierarchy());
        assertTrue("a vacant panel says so", showsEmptyState(panel()));

        workbench.open(DockInput.of(workbench.refFor(FILE)));
        for (int i = 0; i < 12; i++) frameAndPump();
        assertNotNull("came back to the .cgui and the panel stayed empty", panel().hierarchy());
        assertFalse("the note stays over the tree", showsEmptyState(panel()));
    }

    /** The container shows the window's note in its place: the note is laid out and the window is not. */
    private static boolean showsEmptyState(HierarchyToolWindow window) {
        return window.get(EmptyState.NOTE).box() != null && window.box() == null;
    }

    /**
     * <b>Clicking the canvas keeps working, with the hierarchy live beside it.</b>
     *
     * <p>Reported as "click an element and the handles vanish and it stays broken until I restart" —
     * which only happens with the Hierarchy panel up, so the two selections are being kept in step by
     * something the isolated fixtures do not have.</p>
     */
    @Test
    public void clickingTheCanvasRepeatedlyKeepsSelecting() {
        workbench.open(DockInput.of(workbench.refFor(FILE)));
        for (int i = 0; i < 16; i++) frameAndPump();

        UIBuilderView editor = builder();
        UIElement title = editor.document().root().children().get(0);
        // WHAT IS CLICKED is where the pane draws it; what is selected is the document's node.
        UIElement drawn = editor.shownTree().shown(title);

        clickOn(drawn);
        assertSame("first click selected nothing", title, editor.selection().node());
        assertSame(drawn, editor.handles().target());

        // BLANK PAGE, well below the content: #root is exactly as tall as its one text child, so there
        // is no root-only area to aim at -- the honest "click away" is the artboard's own empty space.
        clickBlankPage(editor);
        assertNull("clicking blank canvas should deselect", editor.selection().node());

        clickOn(drawn);
        assertSame("the second click on the element did nothing -- input is stuck",
                title, editor.selection().node());
        assertSame("the handles came off and never came back", drawn, editor.handles().target());
    }

    private UIBuilderView builder() {
        DocumentEditor view = workbench.editors().active().editor();
        return (UIBuilderView) view;
    }

    private void clickBlankPage(UIBuilderView editor) {
        Box board = editor.artboard().box();
        // Near the board's top-left, below the one text line: the board opens at zoom 1 and runs past the pane.
        Vector2f at = Transform2D.apply(board.localToWorld(), 100f, 200f);
        press(at);
        frameAndPump();
        release(at);
        frameAndPump();
    }

    private void press(Vector2f at) {
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(
                Math.round(at.x()), Math.round(at.y()), 0, 0, CgMouseCodes.LEFT_BUTTON, true, 0f, 1L));
    }

    private void release(Vector2f at) {
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(
                Math.round(at.x()), Math.round(at.y()), 0, 0, CgMouseCodes.LEFT_BUTTON, false, 0f, 2L));
    }

    private void clickOn(UIElement element) {
        Box box = element.box();
        assertNotNull("nothing laid out to click", box);
        Vector2f at = Transform2D.apply(box.localToWorld(),
                Math.min(4f, box.width() * 0.5f), box.height() * 0.5f);
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(
                Math.round(at.x()), Math.round(at.y()), 0, 0, CgMouseCodes.LEFT_BUTTON, true, 0f, 1L));
        frameAndPump();
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(
                Math.round(at.x()), Math.round(at.y()), 0, 0, CgMouseCodes.LEFT_BUTTON, false, 0f, 2L));
        frameAndPump();
    }

    /**
     * <b>The twisty folds the branch, and does not choose it.</b>
     *
     * <p>Reported as "now it's just a view, I can't actually fold them". Both halves matter: a chevron
     * that folds and also selects makes opening a branch indistinguishable from choosing it, so the
     * inspector and the canvas jump to whatever was opened.</p>
     */
    @Test
    public void pressingTheTwistyFoldsWithoutSelecting() {
        workbench.open(DockInput.of(workbench.refFor(FILE)));
        for (int i = 0; i < 16; i++) frameAndPump();

        var tree = panel().hierarchy().tree();
        int before = tree.visibleRows().size();
        assertTrue("nothing to fold", before >= 2);

        clickOn(twistyOfRow(0));
        // requestToggle defers to the next tick, and the re-flatten is a frame after that.
        for (int i = 0; i < 4; i++) frameAndPump();

        assertTrue("the branch never folded: still " + tree.visibleRows().size() + " rows",
                tree.visibleRows().size() < before);
        assertNull("folding a branch is not choosing it", builder().selection().node());
    }

    /** The chevron of a realised row — found through the list, since rows are recycled. */
    private UIElement twistyOfRow(int index) {
        UIElement row = panel().hierarchy().tree().realisedRows().get(index);
        assertNotNull("row " + index + " is not realised", row);
        for (UIElement child : row.composedSubtree()) {
            if (child.hasClass(TreeView.TWISTY_CLASS)) return child;
        }
        throw new AssertionError("the row has no twisty to press");
    }

    /** <b>Unsaved work adopted into the {@code .cgui} in front</b> replaces its root, and the panel keeps its rows. */
    @Test
    public void aRestoredUnsavedCguiFillsTheHierarchyPanel() {
        workbench.open(DockInput.of(workbench.refFor(FILE)));
        for (int i = 0; i < 16; i++) frameAndPump();
        WorkspaceClient workspace = workbench.workspace();
        workspace.setStorage(new CgInMemoryConfigStorage());
        workspace.backup().save(Resource.of(FILE), SOURCE.replace("bao", "unsaved").getBytes(StandardCharsets.UTF_8),
                "whatever");
        workbench.editors().restoreUnsavedWork();
        for (int i = 0; i < 16; i++) frameAndPump();

        HierarchyToolWindow window = panel();
        assertNotNull("the panel is empty with a restored .cgui in front", window.hierarchy());
        assertTrue("rows " + window.hierarchy().tree().visibleRows(),
                window.hierarchy().tree().visibleRows().size() >= 2);
    }

    /**
     * <b>A relaunch: the session puts the {@code .cgui} in front, and a backup of a file with no tab lands after.</b>
     *
     * <p>Reported as the panel empty on launch until another tab was opened and this one clicked again.</p>
     */
    @Test
    public void aBackupRestoredAtLaunchLeavesTheSessionsTabInFront() {
        workbench.open(DockInput.of(workbench.refFor(FILE)));
        for (int i = 0; i < 16; i++) frameAndPump();
        WorkbenchSession session = new WorkbenchSession(workbench);
        String record = session.toJson(1200, 800);
        for (DockLeaf leaf : new ArrayList<>(workbench.dock().layout().leaves())) {
            DockGroup group = workbench.dock().groupFor(leaf);
            if (group != null) for (DockPanelRef each : new ArrayList<>(group.panels())) workbench.dock().closePanel(each);
        }
        for (int i = 0; i < 4; i++) frameAndPump();

        WorkspaceClient workspace = workbench.workspace();
        workspace.setStorage(new CgInMemoryConfigStorage());
        workspace.backup().save(Resource.of(FILE), SOURCE.replace("bao", "unsaved").getBytes(StandardCharsets.UTF_8), "a");
        workspace.backup().save(Resource.of(OTHER), "unsaved notes\n".getBytes(StandardCharsets.UTF_8), "b");
        assertTrue(session.fromJson(record));
        workbench.editors().restoreUnsavedWork();
        for (int i = 0; i < 16; i++) frameAndPump();

        assertEquals("a restored backup took the front from the tab on screen",
                Resource.of(FILE), workbench.editors().active() == null ? null : workbench.editors().active().resource());
        assertNotNull("the panel is empty with the session's .cgui in front", panel().hierarchy());
    }

    /**
     * <b>Focusing a file it cannot describe beside a canvas keeps the tree.</b> The Hierarchy follows the {@code .cgui}
     * on screen that was last in front, not the tab with focus: a CSS file in the other split has no tree, and the
     * canvas is still there to edit. It empties when that {@code .cgui} leaves the screen.
     */
    @Test
    public void aFileInAnotherSplitDoesNotEmptyIt() {
        workbench.open(DockInput.of(workbench.refFor(FILE)));
        for (int i = 0; i < 16; i++) frameAndPump();
        assertNotNull("never came up at all", panel().hierarchy());

        DockPanelRef page = workbench.refFor(FILE);
        DockPanelRef notes = workbench.refFor(OTHER);
        workbench.dock().layout().drop(workbench.dock().layout().leafContaining(page), DockDropZone.SPLIT_RIGHT,
                new DockLeaf(notes));
        workbench.dock().requestRebuild();
        for (int i = 0; i < 16; i++) frameAndPump();
        assertTrue(workbench.dock().activatePanel(notes));
        for (int i = 0; i < 12; i++) frameAndPump();

        assertEquals("the split's file is not in front", OTHER.toString(),
                String.valueOf(workbench.activeResource()));
        assertEquals("both editors are on screen", 2, workbench.editors().visible().size());
        assertNotNull("focusing the text file beside it emptied the tree", panel().hierarchy());

        workbench.dock().closePanel(page);
        for (int i = 0; i < 12; i++) frameAndPump();
        assertNull("the .cgui left the screen and the tree stayed", panel().hierarchy());
    }

    /** A torn-out window's editors are the workbench's: on screen while it is, active while you work in it. */
    @Test
    public void aTornOutWindowIsOnScreenUntilMinimised() {
        workbench.open(DockInput.of(workbench.refFor(FILE)));
        workbench.open(DockInput.of(workbench.refFor(OTHER)));
        for (int i = 0; i < 16; i++) frameAndPump();

        DockPanelRef page = workbench.refFor(FILE);
        DockPanelRef notes = workbench.refFor(OTHER);
        workbench.dock().layout().leafContaining(page).remove(page);
        workbench.dock().requestRebuild();
        DockWindow torn = new DockWindow(workbench.dock(), DockLayout.of(new DockLeaf(page)), "new.cgui");
        for (int i = 0; i < 16; i++) frameAndPump();
        assertEquals(List.of(torn), workbench.dock().windows());

        assertTrue(workbench.dock().activatePanel(notes));
        for (int i = 0; i < 12; i++) frameAndPump();
        assertEquals(OTHER.toString(), String.valueOf(workbench.activeResource()));
        assertNotNull("the .cgui in its own window is on screen, and the tree emptied", panel().hierarchy());

        assertTrue(workbench.dock().activatePanel(page));
        for (int i = 0; i < 12; i++) frameAndPump();
        assertSame("working in the window did not make it the active dock", torn.area(), workbench.dock().activeArea());
        assertEquals(FILE.toString(), String.valueOf(workbench.activeResource()));

        torn.window().hide();
        for (int i = 0; i < 12; i++) frameAndPump();
        assertSame(workbench.dock(), workbench.dock().activeArea());
        assertNull("a minimised window is not on screen", panel().hierarchy());

        torn.window().destroy();
        for (int i = 0; i < 4; i++) frameAndPump();
        assertTrue(workbench.dock().windows().isEmpty());
    }

    /** With nothing open it is empty, which is the state it must not be stuck in. */
    @Test
    public void withNoBuilderInFrontItIsEmpty() {
        for (int i = 0; i < 8; i++) frameAndPump();
        assertNotNull(panel());
        assertNull(panel().hierarchy());
    }
}
