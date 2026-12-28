package com.crystalgui.workbench.toolwindow;

import static org.junit.Assert.assertFalse;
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
import com.crystalgui.core.dispose.Disposable;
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
import com.crystalgui.style.CssDefaults;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiTestBase;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.workbench.Workbench;
import com.crystalgui.workbench.region.DockRegion;

/** A mod's panel in a workbench on the web's starting values keeps today's, unless it says otherwise. */
public class ContributedContentTest extends UiTestBase {

    private static final String PROJECT = "scratch";

    private CgProtocolConnection<Object> serverEnd;
    private CgProtocolConnection<Object> clientEnd;
    private UIDocument document;
    private Workbench workbench;

    @Before
    public void openWorkbench() {
        CgProtocols.resetForTesting();
        WorkspaceService service = new WorkspaceService(
                new ProjectRegistry().register(() -> List.of(
                        new WorkspaceProject(PROJECT, "Scratch", Paths.get("/srv/scratch")))),
                new InMemoryFileSystem().seed(PROJECT + ":Main.java", "class Main { }"), WorkspacePermission.ALLOW_ALL);
        CgInMemoryTransport<Object>[] link = CgInMemoryTransport.pair();
        serverEnd = CgProtocols.open(link[0], CgPlainOps.INSTANCE, () -> { }, "host");
        clientEnd = CgProtocols.open(link[1], CgPlainOps.INSTANCE, () -> { }, null);
        new WorkspaceBinding<>(service, new ProjectManager(service, FileLane.inline()), WorkspaceActor.LOCAL, "host",
                CgPlainOps.INSTANCE).installOn(serverEnd);

        workbench = new Workbench(WorkspaceClient.of(clientEnd).project(PROJECT), List.of());
        workbench.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.append(workbench);
    }

    @After
    public void closeWorkbench() {
        if (workbench != null) workbench.dispose();
        if (clientEnd != null) clientEnd.close("test over");
        if (serverEnd != null) serverEnd.close("test over");
        CgProtocols.resetForTesting();
    }

    @Test
    public void aModsPanelKeepsTodaysValuesAndOneThatAsksTakesTheWebs() {
        UIElement said = new UIElement();
        said.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        UIElement unsaid = new UIElement();
        UIElement child = new UIElement();
        unsaid.append(child);

        Disposable first = show("test:unsaid", unsaid);
        assertFalse("the panel", unsaid.getStyle().webDefaults());
        assertFalse("what is inside it", child.getStyle().webDefaults());
        first.dispose();

        Disposable second = show("test:said", said);
        assertTrue("a panel that says web", said.getStyle().webDefaults());
        second.dispose();
    }

    private Disposable show(String type, UIElement view) {
        Disposable handle = workbench.registerToolWindow(
                ToolWindowKind.of(type, type).region(DockRegion.AUXILIARY).view(ctx -> view));
        workbench.showPanel(type);
        for (int i = 0; i < 3; i++) document.frame(0.05f, 1200, 800);
        return handle;
    }
}
