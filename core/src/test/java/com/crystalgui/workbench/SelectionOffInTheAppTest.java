package com.crystalgui.workbench;

import static org.junit.Assert.assertEquals;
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
import com.crystalgui.ui.dom.UserSelects;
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
import com.crystalgui.html.view.HtmlView;
import com.crystalgui.style.property.visual.UserSelect;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/** An app's words are dragged over, not read out of: nothing of the workbench's own is selectable. */
public class SelectionOffInTheAppTest extends UiDocumentTestBase {

    private static final String PROJECT = "scratch";

    private Workbench workbench;
    private CgInMemoryTransport<Object>[] link;
    private CgProtocolConnection<Object> serverEnd;
    private CgProtocolConnection<Object> clientEnd;

    @Before
    public void openWorkbench() {
        CgProtocols.resetForTesting();
        InMemoryFileSystem files = new InMemoryFileSystem()
                .seed(PROJECT + ":Main.java", "class Main { }")
                .seed(PROJECT + ":Other.java", "class Other { }")
                .seed(PROJECT + ":test.shadergraph", "{}");
        WorkspaceService service = new WorkspaceService(
                new ProjectRegistry().register(() -> List.of(
                        new WorkspaceProject(PROJECT, "Scratch", Paths.get("/srv/scratch")))),
                files, WorkspacePermission.ALLOW_ALL);
        link = CgInMemoryTransport.pair();
        serverEnd = CgProtocols.open(link[0], CgPlainOps.INSTANCE, () -> { }, "host");
        clientEnd = CgProtocols.open(link[1], CgPlainOps.INSTANCE, () -> { }, null);
        new WorkspaceBinding<>(service, new ProjectManager(service, FileLane.inline()), WorkspaceActor.LOCAL, "host",
                CgPlainOps.INSTANCE).installOn(serverEnd);

        workbench = new Workbench(WorkspaceClient.of(clientEnd).project(PROJECT));
        UIElement root = new UIElement().layout(l -> l.width(1400).height(900));
        root.append(workbench);
        document.append(root);
        document.styleEngine().addStylesheet(StyleSheet.DEFAULT);
        viewport(1400, 900);
        for (int i = 0; i < 3; i++) frameAndPump();
    }

    @After
    public void close() {
        CgProtocols.resetForTesting();
    }

    private void frameAndPump() {
        frame();
        link[0].deliver();
        link[1].deliver();
        serverEnd.tick();
        clientEnd.tick();
    }

    private void settle() {
        for (int i = 0; i < 20; i++) frameAndPump();
    }

    private void open(String name) {
        workbench.open(Resource.of(CgPath.parse(PROJECT + ":" + name)));
        settle();
    }

    @Test
    public void noTextOfTheWorkbenchsOwnCanBeSelected() {
        open("Main.java");
        int texts = 0;
        for (UIElement each : document.composedSubtree()) {
            if (!(each instanceof UIText) || ownsText(each)) continue;
            texts++;
            assertEquals(((UIText) each).readText(), UserSelect.NONE, UserSelects.used(each));
        }
        assertTrue("only " + texts, texts > 10);
    }

    /** A document being read or edited, which is content and not the app. */
    private static boolean ownsText(UIElement element) {
        for (UIElement at = element; at != null; at = at.composedParent()) {
            if (at instanceof HtmlView || at.consumesTextInput()) return true;
        }
        return false;
    }
}
