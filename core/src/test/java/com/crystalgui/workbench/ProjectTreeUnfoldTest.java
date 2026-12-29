package com.crystalgui.workbench;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.crystalgraphics.net.CgInMemoryTransport;
import com.crystalgraphics.net.protocol.CgProtocolConnection;
import com.crystalgraphics.net.protocol.CgProtocols;
import com.crystalgraphics.serialization.CgPlainOps;
import com.crystalgui.app.crystaleditor.CrystalEditor;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.fs.project.ProjectRegistry;
import com.crystalgui.fs.project.WorkspaceProject;
import com.crystalgui.fs.provider.InMemoryFileSystem;
import com.crystalgui.fs.server.FileLane;
import com.crystalgui.fs.server.ProjectManager;
import com.crystalgui.fs.server.WorkspaceActor;
import com.crystalgui.fs.server.WorkspaceBinding;
import com.crystalgui.fs.server.WorkspaceService;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.widget.collection.tree.TreeView;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UIElementRegistry;
import com.crystalgui.workbench.explorer.ProjectFileTree;
import java.nio.file.Paths;
import java.util.List;
import org.junit.After;
import org.junit.Test;

/** What the project tree has open when a project is shown: all of {@code src} for a new one, the root otherwise. */
public class ProjectTreeUnfoldTest extends UiDocumentTestBase {

    private static final String PROJECT = "scratch";

    private Workbench workbench;
    private Runnable pump;

    @After
    public void closeWorkbench() {
        workbench.dispose();
        CgProtocols.resetForTesting();
    }

    @Test
    public void aNewProjectOpensAllOfSrcAndNothingElse() {
        List<CgPath> open = openScratch(true);
        CgPath main = CgPath.parse(PROJECT + ":src/main/java/com/example/app/Main.java");
        // The compact row src/main stands for the folders it holds
        assertTrue("open: " + open, open.contains(workbench.projectListing().visibleRowFor(main.parent())));
        assertTrue("open: " + open, open.contains(CgPath.ofProject(PROJECT)));
        assertFalse("open: " + open, open.contains(CgPath.parse(PROJECT + ":notes")));
    }

    @Test
    public void anOpenedProjectOpensItsRootAlone() {
        List<CgPath> open = openScratch(false);
        assertEquals(List.of(CgPath.ofProject(PROJECT)), open);
    }

    @Test
    public void openingAFolderByHandFollowsTheSingleFolderInside() {
        openScratch(false);
        TreeView<CgPath> view = tree(workbench).treeView();
        CgPath app = CgPath.parse(PROJECT + ":src/main/java/com/example/app");
        CgPath java = CgPath.parse(PROJECT + ":src/main/java");
        view.toggleExpanded(CgPath.parse(PROJECT + ":src"));
        pump.run();
        view.toggleExpanded(java);
        pump.run();

        assertTrue("open: " + view.expandedItems(), view.isExpanded(app));
        assertEquals("app", workbench.projectListing().rowLabel(app));

        workbench.projectListing().setCompactFolders(true);
        pump.run();
        assertEquals("com.example.app", workbench.projectListing().rowLabel(app));
        assertTrue("open: " + view.expandedItems(), view.isExpanded(app));
    }

    private List<CgPath> openScratch(boolean justMade) {
        CgProtocols.resetForTesting();
        UIElementRegistry.bootstrap();
        InMemoryFileSystem files = new InMemoryFileSystem()
                .seed(PROJECT + ":src/main/java/com/example/app/Main.java", "class Main {}\n")
                .seed(PROJECT + ":src/main/js/Main.js", "\n")
                .seed(PROJECT + ":notes/todo.md", "\n");
        WorkspaceService service = new WorkspaceService(
                new ProjectRegistry().register(() -> List.of(
                        new WorkspaceProject(PROJECT, "Scratch", Paths.get("/srv/scratch")))),
                files, (actor, project, path, operation) -> true);
        CgInMemoryTransport<Object>[] link = CgInMemoryTransport.pair();
        CgProtocolConnection<Object> server = CgProtocols.open(link[0], CgPlainOps.INSTANCE, () -> { }, "host");
        CgProtocolConnection<Object> client = CgProtocols.open(link[1], CgPlainOps.INSTANCE, () -> { }, null);
        new WorkspaceBinding<>(service, new ProjectManager(service, FileLane.inline()), WorkspaceActor.LOCAL, "host",
                CgPlainOps.INSTANCE).installOn(server);

        WorkspaceClient workspace = WorkspaceClient.of(client);
        if (justMade) workspace.markNew(PROJECT);
        workbench = new Workbench(workspace.project(PROJECT), CrystalEditor.EXTENSIONS);
        UIElement root = new UIElement().layout(l -> l.width(1200).height(800));
        root.append(workbench);
        document.append(root);
        pump = () -> {
            for (int i = 0; i < 40; i++) {
                frame();
                link[0].deliver();
                link[1].deliver();
                server.tick();
                client.tick();
            }
        };
        pump.run();

        return tree(workbench).treeView().expandedItems();
    }

    private static ProjectFileTree tree(UIElement from) {
        if (from instanceof ProjectFileTree found) return found;
        for (UIElement child : from.children()) {
            ProjectFileTree found = tree(child);
            if (found != null) return found;
        }
        return null;
    }
}
