package com.crystalgui.desktop.app;

import com.crystalgraphics.net.CgInMemoryTransport;
import com.crystalgraphics.net.protocol.CgProtocolConnection;
import com.crystalgraphics.net.protocol.CgProtocols;
import com.crystalgraphics.serialization.CgPlainOps;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.core.dispose.Disposer;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.motion.WindowAnimator;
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
import com.crystalgui.style.theme.UiThemeManager;
import com.crystalgui.text.lang.ProjectSourcesRegistry;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.widget.config.inspector.InspectorRegistry;
import com.crystalgui.workbench.app.WorkbenchApplication;
import com.crystalgui.workbench.projects.RecentProjects;
import com.crystalgui.workbench.projects.WelcomeApplication;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import org.junit.After;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import org.junit.Before;
import org.junit.Test;

/** One window per project: two side by side, each with its own tabs, and each restored on its own. */
public class ProjectWindowsTest {

    private static final ApplicationKind EDITOR = ApplicationKind.define("test:project-editor").title("Editor")
            .needs(WorkspaceClient.class).windowPerResource()
            .launch(context -> WorkbenchApplication.of(context).start()).build();

    private final long[] nanos = {1_000_000_000L};
    private CgInMemoryTransport<Object>[] link;
    private CgProtocolConnection<Object> serverEnd;
    private CgProtocolConnection<Object> clientEnd;
    private WorkspaceClient workspace;
    private UIDocument surface;
    private Desktop desktop;
    private Path home;
    private boolean animationsWere;

    @Before
    public void openDesktop() throws IOException {
        CgProtocols.resetForTesting();
        InMemoryFileSystem files = new InMemoryFileSystem().seed("quest:Quest.java", "class Quest { }")
                .seed("board:Board.java", "class Board { }");
        WorkspaceService service = new WorkspaceService(
                new ProjectRegistry().register(() -> List.of(
                        new WorkspaceProject("quest", "Quest", Paths.get("/srv/quest")),
                        new WorkspaceProject("board", "Board", Paths.get("/srv/board")))),
                files, WorkspacePermission.ALLOW_ALL);
        link = CgInMemoryTransport.pair();
        serverEnd = CgProtocols.open(link[0], CgPlainOps.INSTANCE, () -> { }, "host");
        clientEnd = CgProtocols.open(link[1], CgPlainOps.INSTANCE, () -> { }, null);
        new WorkspaceBinding<>(service, new ProjectManager(service, FileLane.inline()), WorkspaceActor.LOCAL, "host",
                CgPlainOps.INSTANCE).installOn(serverEnd);
        workspace = WorkspaceClient.of(clientEnd);

        animationsWere = WindowAnimator.isEnabled();
        WindowAnimator.setEnabled(false);
        home = Files.createTempDirectory("projects");
        surface = new UIDocument();
        surface.timeline().virtualClock(() -> nanos[0]);
        desktop = Desktop.of(surface);
        desktop.runtime().useStorage(home);
        desktop.applications().install(EDITOR);
    }

    @After
    public void closeDesktop() {
        for (Application running : desktop.applications().running()) running.dispose();
        UiThemeManager.getInstance().resetForTesting();
        InspectorRegistry.resetForTesting();
        ProjectSourcesRegistry.resetForTesting();
        Disposer.resetForTesting();
        CgProtocols.resetForTesting();
        WindowAnimator.setEnabled(animationsWere);
    }

    private void frames(int count) {
        for (int i = 0; i < count; i++) {
            nanos[0] += 250_000_000L;
            surface.frame(0.25f, 1200, 800);
            link[0].deliver();
            link[1].deliver();
            serverEnd.tick();
            clientEnd.tick();
        }
    }

    private WorkbenchApplication open(String project) {
        WorkbenchApplication app = (WorkbenchApplication) desktop.applications()
                .launch(EDITOR, workspace, List.of(Resource.of(CgPath.of(project, ""))));
        assertNotNull(app);
        frames(10);
        return app;
    }

    @Test
    public void aSecondProjectGetsItsOwnWindowAndTheSameOneComesForward() {
        WorkbenchApplication quest = open("quest");
        WorkbenchApplication board = open("board");

        assertNotSame(quest, board);
        assertEquals(List.of(CgPath.of("quest", "")), quest.workbench().projects().roots());
        assertEquals(List.of(CgPath.of("board", "")), board.workbench().projects().roots());
        assertSame("a project already open is brought forward", quest, open("quest"));
        assertEquals(2, desktop.applications().running().size());
    }

    private List<String> toReopen() {
        return new RecentProjects(desktop.runtime().workspaceStore(WorkbenchApplication.identityFor(workspace))).toReopen();
    }

    @Test
    public void theProjectLastInFrontIsReopenedLast() {
        WorkbenchApplication quest = open("quest");
        open("board");
        assertEquals(List.of("quest", "board"), toReopen());

        desktop.applicationHost().activate(quest);
        frames(3);
        assertEquals(List.of("board", "quest"), toReopen());

        // Quitting activates what is behind each window as it goes, which is nobody's choice
        for (Application running : desktop.applications().running()) running.dispose();
        frames(3);
        assertEquals(List.of("board", "quest"), toReopen());

        open("board");
        assertEquals("a project with no window in this run is dropped", List.of("board"), toReopen());
    }

    @Test
    public void closedOneAtATimeOnlyTheLastIsReopened() {
        WorkbenchApplication quest = open("quest");
        WorkbenchApplication board = open("board");
        close(board);
        close(quest);
        assertEquals(List.of("quest"), toReopen());
    }

    @Test
    public void closingEveryWindowClosesEveryProject() {
        WorkbenchApplication quest = open("quest");
        WorkbenchApplication board = open("board");
        for (Application each : List.of(quest, board)) DesktopApplicationHost.mainOf(each).frame().requestCloseWithOthers();
        frames(5);
        assertEquals(List.of(), toReopen());
    }

    private void close(WorkbenchApplication editor) {
        DesktopApplicationHost.mainOf(editor).frame().requestClose();
        frames(5);
    }

    private static final ApplicationKind WELCOMING = ApplicationKind.define("test:welcoming-editor").title("Editor")
            .needs(WorkspaceClient.class).windowPerResource()
            .launch(context -> WorkbenchApplication.projectOf(context.launchedWith()) == null
                    ? new WelcomeApplication(context) : WorkbenchApplication.of(context).start())
            .build();

    @Test
    public void openingWithNoProjectBringsBackWhatWasOpenWithTheLastInFront() {
        RecentProjects record = new RecentProjects(desktop.runtime().workspaceStore("local"));
        record.opened("board");
        record.opened("quest");
        desktop.applications().install(WELCOMING);

        desktop.applications().launch(WELCOMING, workspace, List.of());
        frames(60);

        assertEquals(List.of("board", "quest"), toReopen());
        assertEquals("the welcome screen gave way to the two", 2, desktop.applications().running().size());
        assertEquals("test:welcoming-editor.quest", desktop.windowManager().activeWindow().key());
    }

    @Test
    public void eachProjectWindowIsSavedUnderItsOwnKey() {
        assertEquals("test:project-editor.quest", DesktopApplicationHost.mainOf(open("quest")).frame().key());
        assertEquals("test:project-editor.board", DesktopApplicationHost.mainOf(open("board")).frame().key());
    }

    @Test
    public void eachProjectRestoresItsOwnTabs() {
        WorkbenchApplication quest = open("quest");
        WorkbenchApplication board = open("board");
        quest.workbench().open(Resource.of(CgPath.of("quest", "Quest.java")));
        board.workbench().open(Resource.of(CgPath.of("board", "Board.java")));
        frames(20);
        for (Application running : desktop.applications().running()) running.dispose();

        assertEquals(List.of(CgPath.of("board", "Board.java")), open("board").workbench().openTabPaths());
        assertEquals(List.of(CgPath.of("quest", "Quest.java")), open("quest").workbench().openTabPaths());
    }
}
