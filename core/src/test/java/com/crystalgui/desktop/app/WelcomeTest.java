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
import com.crystalgui.workbench.projects.WelcomeApplication;
import com.crystalgui.workbench.projects.WelcomeView;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.style.sheet.StyleSheet;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** With no project the editor asks for one, and New Project makes it with its starters and opens it. */
public class WelcomeTest {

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
        new WorkspaceBinding<>(service, new ProjectManager(service, FileLane.inline()), WorkspaceActor.LOCAL, "host",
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
        for (UIElement name : surface.querySelectorAll(".welcome-name")) names.add(((UIText) name).getText());
        return names;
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
        for (Application running : desktop.applications().running()) desktop.applications().dispose(running);
        frames(5);

        launch();
        assertEquals(List.of("beta", "alpha"), rows());
    }
}
