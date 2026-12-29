package com.crystalgui.desktop.app;

import java.awt.image.BufferedImage;
import java.util.Collections;
import java.nio.charset.StandardCharsets;
import com.crystalgui.widget.overlay.Menu;
import com.crystalgui.widget.overlay.MenuItem;
import com.crystalgui.workbench.projects.ProjectsPopup;
import com.crystalgui.workbench.projects.ProjectWindows;
import com.crystalgui.workbench.chrome.menu.MenuBarView;
import com.crystalgui.desktop.window.WindowBounds;
import com.crystalgui.core.data.DataProvider;
import com.crystalgraphics.net.CgInMemoryTransport;
import com.crystalgraphics.net.protocol.CgProtocolConnection;
import com.crystalgraphics.net.protocol.CgProtocols;
import com.crystalgraphics.serialization.CgPlainOps;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.core.data.ReadOnlyVec2f;
import com.crystalgui.core.dispose.Disposer;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.motion.WindowAnimator;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.fs.project.ProjectFolders;
import com.crystalgui.fs.project.ProjectRegistry;
import com.crystalgui.fs.server.FileLane;
import com.crystalgui.fs.provider.LocalFileSystem;
import com.crystalgui.fs.server.ProjectManager;
import com.crystalgui.fs.server.WorkspaceActor;
import com.crystalgui.fs.server.WorkspaceBinding;
import com.crystalgui.fs.server.WorkspaceHost;
import com.crystalgui.fs.server.WorkspacePermission;
import com.crystalgui.fs.server.WorkspaceService;
import com.crystalgui.style.theme.UiThemeManager;
import com.crystalgui.text.lang.ProjectSourcesRegistry;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.config.inspector.InspectorRegistry;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Checkbox;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.text.UIText;
import com.crystalgui.workbench.app.WorkbenchApplication;
import com.crystalgui.workbench.WorkbenchSettings;
import com.crystalgui.workbench.projects.WelcomeApplication;
import com.crystalgui.workbench.projects.WelcomeView;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.event.MouseEvent;
import com.crystalgui.workbench.projects.ProjectIcon;
import org.joml.Vector2f;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import javax.imageio.ImageIO;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * With no project the editor asks for one; New Project makes it with its starters; a window moves between projects,
 * or a second one opens beside it, and unsaved work stays with its project.
 */
public class ProjectsTest {

    private static final ApplicationKind EDITOR = ApplicationKind.define("test:welcome-editor").title("Editor")
            .needs(WorkspaceClient.class).windowPerResource()
            .launch(context -> WorkbenchApplication.projectOf(context.launchedWith()) == null
                    ? new WelcomeApplication(context)
                    : WorkbenchApplication.of(context).start()).build();

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    private final long[] nanos = {1_000_000_000L};
    private CgInMemoryTransport<Object>[] link;
    private CgProtocolConnection<Object> serverEnd;
    private CgProtocolConnection<Object> clientEnd;
    private WorkspaceClient workspace;
    private UIDocument surface;
    private ProjectManager manager;
    private Desktop desktop;
    private Path projects;
    private boolean animationsWere;

    @Before
    public void openDesktop() throws IOException {
        CgProtocols.resetForTesting();
        projects = folder.newFolder("projects").toPath();
        ProjectFolders folders = new ProjectFolders(projects, WorkspaceHost.DEFAULT_EXCLUDES);
        ProjectRegistry registry = new ProjectRegistry().register(folders);
        WorkspaceService service = new WorkspaceService(registry, new LocalFileSystem(registry),
                WorkspacePermission.ALLOW_ALL).setProjectFolders(folders, made -> { });
        link = CgInMemoryTransport.pair();
        serverEnd = CgProtocols.open(link[0], CgPlainOps.INSTANCE, () -> { }, "host");
        clientEnd = CgProtocols.open(link[1], CgPlainOps.INSTANCE, () -> { }, null);
        manager = new ProjectManager(service, FileLane.inline());
        new WorkspaceBinding<>(service, manager, WorkspaceActor.LOCAL, "host",
                CgPlainOps.INSTANCE).installOn(serverEnd);
        workspace = WorkspaceClient.of(clientEnd);

        animationsWere = WindowAnimator.isEnabled();
        WindowAnimator.setEnabled(false);
        surface = new UIDocument();
        surface.styles().addStylesheet(StyleSheet.DEFAULT);
        surface.timeline().virtualClock(() -> nanos[0]);
        desktop = Desktop.of(surface);
        desktop.runtime().useStorage(folder.newFolder("client").toPath());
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
            manager.update(0.25f);
            clientEnd.tick();
        }
    }

    private Application launch() {
        Application app = desktop.applications().launch(EDITOR, workspace);
        assertNotNull(app);
        frames(10);
        return app;
    }

    private List<String> rows() {
        List<String> names = new ArrayList<>();
        for (UIElement name : surface.querySelectorAll(".project-name")) names.add(((UIText) name).getText());
        return names;
    }

    private void mouseDown(UIElement element) {
        element.document().input().send(element,
                new MouseEvent.Down(element, new ReadOnlyVec2f(new Vector2f()), 0, 1));
        frames(10);
    }

    private void press(String selector) {
        Button button = (Button) surface.querySelector(selector);
        assertNotNull(selector, button);
        button.onPressed.emit();
        frames(10);
    }

    private void create(String name) {
        press("." + WelcomeView.NEW_CLASS);
        ((TextField) surface.querySelector(".new-project textfield")).setText(name);
        ((Checkbox) surface.querySelectorAll(".new-project checkbox").get(1)).setChecked(true);
        press(".new-project-create");
    }

    @Test
    public void aNewProjectIsMadeWithItsStartersAndOpened() {
        Application welcome = launch();
        assertTrue(welcome instanceof WelcomeApplication);
        WindowFrame window = desktop.windowManager().windows().get(0);
        assertTrue("sized though it was opened before the desktop was laid out", window.isSized());
        assertTrue("and centred at that size", window.box().x() + window.box().width() <= 1200
                && window.box().y() + window.box().height() <= 732);
        assertNotNull("says there are none", surface.querySelector(".welcome-empty"));

        create("Quest Board");

        Path made = projects.resolve("quest-board");
        assertTrue(Files.isRegularFile(made.resolve("src/main/java/Main.java")));
        assertTrue(Files.isRegularFile(made.resolve("src/main/js/Main.js")));
        assertTrue(Files.isDirectory(made.resolve("src/main/resources")));
        assertEquals("the editor takes the welcome's place", 1, desktop.applications().running().size());
        WorkbenchApplication editor = (WorkbenchApplication) desktop.applications().running().get(0);
        assertEquals("quest-board", editor.workbench().project().id());
    }

    @Test
    public void theMostRecentlyOpenedIsListedFirst() throws IOException {
        for (String id : new String[] {"alpha", "beta"}) Files.createDirectories(projects.resolve(id));
        desktop.applications().launch(EDITOR, workspace, List.of(Resource.of(CgPath.ofProject("beta"))));
        frames(20);
        // Closed, not quit: startup would open it again
        windows(desktop.applications().running().get(0)).closeProject();
        frames(20);
        quit();

        launch();
        assertEquals(List.of("beta", "alpha"), rows());
    }

    private WorkbenchApplication open(String id) throws IOException {
        Files.createDirectories(projects.resolve(id));
        Application app = desktop.applications().launch(EDITOR, workspace, List.of(Resource.of(CgPath.ofProject(id))));
        frames(20);
        return (WorkbenchApplication) app;
    }

    private static ProjectWindows windows(Application app) {
        return (ProjectWindows) ((DataProvider) app).getData(ProjectWindows.KEY);
    }

    private List<String> shown() {
        List<String> ids = new ArrayList<>();
        for (Application running : desktop.applications().running()) {
            ids.add(running instanceof WorkbenchApplication editor ? editor.workbench().project().id() : "welcome");
        }
        Collections.sort(ids);
        return ids;
    }

    private Button button(String selector, String label) {
        for (UIElement found : surface.querySelectorAll(selector)) {
            if (label.equals(((Button) found).getText())) return (Button) found;
        }
        throw new AssertionError("no " + label + " in " + selector);
    }

    private void answer(String label) {
        button(".open-project button", label).onPressed.emit();
        frames(20);
    }

    @Test
    public void aWindowMovesToAnotherProjectAndBackKeepingItsPlaceAndUnsavedWork() throws IOException {
        Files.createDirectories(projects.resolve("alpha"));
        Files.write(projects.resolve("alpha/notes.txt"), "saved".getBytes(StandardCharsets.UTF_8));
        Files.createDirectories(projects.resolve("beta"));
        WorkbenchApplication alpha = open("alpha");
        AppWindow window = DesktopApplicationHost.mainOf(alpha);
        window.moveTo(40, 30).resizeTo(700, 500);
        Resource notes = Resource.of(CgPath.of("alpha", "notes.txt"));
        alpha.workbench().open(notes);
        frames(20);
        alpha.workbench().activeEditor().buffer().insert(0, "un");
        frames(20);

        windows(alpha).open("beta", "beta");
        frames(5);
        answer("This Window");
        assertEquals(List.of("beta"), shown());
        WorkbenchApplication beta = (WorkbenchApplication) desktop.applications().running().get(0);
        WindowBounds bounds = DesktopApplicationHost.mainOf(beta).bounds(0, 0);
        assertEquals(40, bounds.left(), 0.5f);
        assertEquals(700, bounds.width(), 0.5f);

        windows(beta).open("alpha", "alpha");
        frames(5);
        answer("This Window");
        WorkbenchApplication back = (WorkbenchApplication) desktop.applications().running().get(0);
        frames(20);
        back.workbench().open(notes);
        frames(20);
        assertEquals("unsaved", back.workbench().activeEditor().buffer().toString());
        assertEquals("saved", new String(Files.readAllBytes(projects.resolve("alpha/notes.txt")), StandardCharsets.UTF_8));
    }

    @Test
    public void aSecondProjectOpensInItsOwnWindowAndAnOpenOneIsBroughtForward() throws IOException {
        Files.createDirectories(projects.resolve("beta"));
        WorkbenchApplication alpha = open("alpha");

        windows(alpha).open("beta", "beta");
        frames(5);
        answer("New Window");
        assertEquals(List.of("alpha", "beta"), shown());

        windows(alpha).open("beta", "beta");
        frames(5);
        assertNull("nothing to ask: it has a window", surface.querySelector(".open-project"));
        assertEquals(List.of("alpha", "beta"), shown());
    }

    @Test
    public void theWidgetListsOpenProjectsThenTheRest() throws IOException {
        Files.createDirectories(projects.resolve("beta"));
        open("alpha");
        UIElement widget = surface.querySelector("." + MenuBarView.PROJECT_CLASS);
        ProjectsPopup.show(widget, windows(desktop.applications().running().get(0)));
        frames(10);

        List<String> listed = new ArrayList<>();
        for (UIElement row : surface.querySelector(".projects-popup").children()) {
            if (row.hasClass(Menu.HEADING_CLASS)) listed.add(((UIText) row).getText());
            if (row.hasClass("project-item")) listed.add(((MenuItem) row).getText());
        }
        assertEquals(List.of("Open Projects", "alpha", "Recent Projects", "beta"), listed);

        assertTrue(widget.hasState(MenuBarView.OPEN_STATE));
        ((Menu) surface.querySelector(".projects-popup")).hide();
        assertFalse(widget.hasState(MenuBarView.OPEN_STATE));

        // Pressed twice, it opens and closes, as a menu title does
        mouseDown(widget);
        assertTrue(widget.hasState(MenuBarView.OPEN_STATE));
        mouseDown(widget);
        assertFalse(widget.hasState(MenuBarView.OPEN_STATE));
    }

    @Test
    public void aProjectsOwnIconIsDrawnAndOneUnderTheSmallestIsNot() throws IOException {
        picture("alpha", 16);
        picture("beta", 8);
        WorkbenchApplication alpha = open("alpha");
        frames(20);
        ProjectIcon titled = (ProjectIcon) surface.querySelector("." + MenuBarView.PROJECT_CLASS).querySelector("." + ProjectIcon.CLASS);
        assertTrue(titled.hasState(ProjectIcon.DRAWN_STATE));

        windows(alpha).list(listed -> {
            for (FsMessages.ProjectEntry entry : listed) {
                assertEquals(entry.id(), entry.id().equals("alpha") ? "icon.png" : "", entry.icon().name());
            }
        });
        frames(10);
    }

    private void picture(String project, int side) throws IOException {
        Path folder = Files.createDirectories(projects.resolve(project + "/.crystal"));
        ImageIO.write(new BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB), "png", folder.resolve("icon.png").toFile());
    }

    @Test
    public void renamingShowsInTheWidgetAndDeletingLeavesTheWelcomeScreen() throws IOException {
        open("alpha");
        workspace.renameProject("alpha", "Orrery");
        frames(20);
        assertEquals("Orrery", ((UIText) surface.querySelector("." + MenuBarView.PROJECT_NAME_CLASS)).getText());

        workspace.deleteProject("alpha");
        frames(30);
        assertEquals(List.of("welcome"), shown());
    }

    @Test
    public void aProjectDeletedStraightAwayLeavesTheWelcomeScreen() throws IOException {
        open("alpha");
        workspace.deleteProject("alpha");
        frames(30);
        assertEquals(List.of("welcome"), shown());
    }

    /** The game quit: every application is disposed, its window still open. */
    private void quit() {
        for (Application running : new ArrayList<>(desktop.applications().running())) {
            desktop.applications().dispose(running);
        }
        frames(5);
    }

    private void closeWindow(Application app) {
        DesktopApplicationHost.mainOf(app).close();
        frames(20);
    }

    /** What the editor shows when it is next started. */
    private List<String> startedAgain() {
        quit();
        launch();
        frames(30);
        return shown();
    }

    @Test
    public void quittingBringsEveryProjectBack() throws IOException {
        open("alpha");
        open("beta");
        assertEquals(List.of("alpha", "beta"), startedAgain());
    }

    @Test
    public void aWindowClosedAmongSeveralStaysClosedAndTheLastOneComesBack() throws IOException {
        WorkbenchApplication alpha = open("alpha");
        WorkbenchApplication beta = open("beta");

        closeWindow(beta);
        assertEquals(List.of("alpha"), shown());
        closeWindow(alpha);
        assertEquals(List.of(), shown());

        assertEquals(List.of("alpha"), startedAgain());
    }

    @Test
    public void aClosedProjectIsNotReopened() throws IOException {
        WorkbenchApplication alpha = open("alpha");
        windows(alpha).closeProject();
        frames(20);
        assertEquals(List.of("welcome"), startedAgain());
    }

    @Test
    public void aWindowThatMovedReopensWhereItWentTo() throws IOException {
        Files.createDirectories(projects.resolve("beta"));
        WorkbenchApplication alpha = open("alpha");
        windows(alpha).open("beta", "beta");
        frames(5);
        answer("This Window");
        assertEquals(List.of("beta"), startedAgain());
    }

    @Test
    public void aProjectThatIsGoneIsSkippedAndWithNoneLeftItIsTheWelcomeScreen() throws IOException {
        open("alpha");
        open("beta");
        quit();
        Files.delete(projects.resolve("beta"));
        assertEquals(List.of("alpha"), startedAgain());
        quit();
        workspace.deleteProject("alpha");
        frames(30);
        assertEquals(List.of("welcome"), startedAgain());
    }

    @Test
    public void reopeningCanBeTurnedOff() throws IOException {
        WorkbenchApplication alpha = open("alpha");
        alpha.settingsHost().set(WorkbenchSettings.EDITED_AT, WorkbenchSettings.REOPEN_PROJECTS, false);
        frames(5);
        assertEquals(List.of("welcome"), startedAgain());
    }

    @Test
    public void closingAProjectLeavesTheOthersAndAWelcomeScreen() throws IOException {
        Files.createDirectories(projects.resolve("beta"));
        WorkbenchApplication alpha = open("alpha");
        open("beta");

        windows(alpha).closeProject();
        frames(20);
        assertEquals(List.of("beta", "welcome"), shown());
    }
}
