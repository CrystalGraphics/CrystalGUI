package com.crystalgui.workbench;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.nio.file.Paths;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.crystalgraphics.net.CgInMemoryTransport;
import com.crystalgraphics.net.protocol.CgProtocolConnection;
import com.crystalgraphics.net.protocol.CgProtocols;
import com.crystalgraphics.serialization.CgPlainOps;
import com.crystalgui.document.DocumentReference;
import com.crystalgui.document.DocumentState;
import com.crystalgui.document.EditorInput;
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
import com.crystalgui.fs.server.WorkspacePermission;
import com.crystalgui.fs.server.WorkspaceService;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.workbench.editor.EditorService;

/**
 * <b>The explorer watches its project roots — and did not, on any host, ever.</b>
 *
 * <p>{@code Workbench}'s constructor took one recursive watch per project root, with a comment saying
 * exactly why it matters: <i>"the server pushes fs.changed for anything watched; a create or delete
 * elsewhere shows up here without the tree knowing who did it"</i>. The roots come from the project
 * listing, which is asked for from {@code tickFrame} — after attach, and after a session has opened,
 * because the server discards a call addressed to a window that does not exist yet. So at construction
 * the list is empty, on every host, always: the loop ran over nothing and subscribed to nothing.</p>
 *
 * <p>Nothing failed. Per-document watches are a separate subscription that {@code WorkspaceDocuments}
 * takes for each open file, so a change to a file <em>in a tab</em> still arrived — which is why this
 * reads as "the tree is a bit stale sometimes" rather than as a subscription that was never made.</p>
 *
 * <p>The assertion is on the watch's own listener count rather than on a change arriving, because
 * {@code WorkspaceClient.watch} answers the same object to every caller: this test holds one handle on the
 * root, and what it counts is whether the workbench added itself to it.</p>
 */
public class WorkbenchWatchesProjectRootsTest extends UiDocumentTestBase {

    private static final String PROJECT = "scratch";
    private static final CgPath ROOT = CgPath.of(PROJECT, "");

    private Workbench workbench;
    private WorkspaceClient workspace;
    private CgInMemoryTransport<Object>[] link;
    private CgProtocolConnection<Object> serverEnd;
    private CgProtocolConnection<Object> clientEnd;

    @Before
    public void openWorkbench() {
        CgProtocols.resetForTesting();

        InMemoryFileSystem files = new InMemoryFileSystem().seed(PROJECT + ":Main.java", "class Main { }");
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

    @Test
    public void aWorkbenchWatchesEveryProjectRootOnceTheListingLands() {
        // OUR OWN HANDLE ON THE SAME SUBSCRIPTION. Repeating a watch answers the object that already
        // exists, so this is the very Watch the workbench will find -- and holding it before anything
        // else does is what makes the "before" reading meaningful.
        WorkspaceClient.Watch root = workspace.watch(Resource.of(ROOT), true);
        assertEquals("nothing has listened to the root before the listing lands",
                0, root.onChanged.connectionCount());

        for (int i = 0; i < 8; i++) frameAndPump();

        assertEquals("the listing landed and the tree has its root",
                List.of(ROOT), workbench.projects().roots());
        assertEquals("the workbench watches the project root it was just given -- taking the watch in "
                        + "the constructor watched an empty list",
                1, root.onChanged.connectionCount());

        // AND LETS GO OF IT. A Watch is shared by everything that asked for the same resource, so the
        // subscription itself survives here -- this test is still holding one -- and what must not
        // survive is the workbench's listener on it, which is the end that keeps the workbench, its
        // dock and its documents reachable.
        workbench.dispose();
        assertEquals("a disposed workbench has let go of the root it was watching",
                0, root.onChanged.connectionCount());
    }

    /**
     * <b>A file that goes away takes its tab.</b> A delete from outside only ORPHANS the document — the
     * document layer may not name a tab — so the workbench is where that becomes a closed editor, and
     * the answer has to be the one an in-app delete already gives. A tab holding unsaved work is kept:
     * that buffer is the only copy of the text left anywhere its author can see it.
     */
    @Test
    public void anOrphanedDocumentLosesItsTab() {
        for (int i = 0; i < 8; i++) frameAndPump();

        Resource main = Resource.of(CgPath.of(PROJECT, "Main.java"));
        workbench.editors.open(main);
        for (int i = 0; i < 8; i++) frameAndPump();

        EditorService.Tab tab = workbench.editors.tabFor(EditorInput.of(main));
        assertNotNull("the file opened", tab);
        assertNotNull("and its document is there", tab.document());
        assertFalse("nothing unsaved, so nothing to protect", tab.document().isDirty());

        tab.document().setState(DocumentState.ORPHANED);
        for (int i = 0; i < 4; i++) frameAndPump();

        assertNull("the tab went with the file",
                workbench.editors.tabFor(EditorInput.of(main)));
    }

    /**
     * <b>A deleted file's tab leaves the dock even while something else holds its document</b> -- the
     * Problems panel or the index, which is the ordinary state of a Java file. The dock used to wait for
     * the DOCUMENT to close, so the editor service had closed the tab and the strip still showed it.
     */
    @Test
    public void aDeletedFileLeavesTheDockWhileItsDocumentIsStillHeld() {
        for (int i = 0; i < 8; i++) frameAndPump();
        Resource main = Resource.of(CgPath.of(PROJECT, "Main.java"));
        workbench.open(Resource.of(main.asPath()));
        for (int i = 0; i < 8; i++) frameAndPump();
        DocumentReference held = workbench.documents.reference(main);
        assertNotNull("a second holder, as the Problems panel is", held);
        assertTrue("the file is in the dock", workbench.dock.allPanels().contains(workbench.refForResource(main)));

        workbench.editors.closeDeleted(main);
        for (int i = 0; i < 4; i++) frameAndPump();

        assertFalse("the tab left the dock with the editor",
                workbench.dock.allPanels().contains(workbench.refForResource(main)));
        held.dispose();
    }
}
