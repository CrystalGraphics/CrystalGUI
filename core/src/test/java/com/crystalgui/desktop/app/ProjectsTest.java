package com.crystalgui.desktop.app;

import com.crystalgui.widget.composite.ColorSelector;
import com.crystalgui.viewport.CgUiViewport;
import com.crystalgraphics.platform.input.CgClipboard;
import com.crystalgraphics.platform.input.CgModifiers;
import com.crystalgraphics.platform.input.CgDragDrop;
import java.util.function.BooleanSupplier;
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
import com.crystalgui.core.image.ImageRules;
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
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.ui.box.Box;
import com.crystalgui.core.data.Transform2D;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.config.inspector.InspectorRegistry;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Checkbox;
import com.crystalgui.widget.image.ImagePicker;
import com.crystalgui.widget.overlay.Dropdown;
import com.crystalgui.ui.event.DragEvent;
import com.crystalgui.ui.service.TransferFiles;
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
import com.crystalgui.workbench.projects.NewProjectDialog;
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
import static org.junit.Assert.assertSame;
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

    /** Press and release where the element is drawn, so it is hit tested as a pointer's would be. */
    private void click(UIElement element) {
        Box box = element.box();
        assertNotNull(box);
        Vector2f at = Transform2D.apply(box.localToWorld(), box.width() * 0.5f, box.height() * 0.5f);
        UIDocument document = element.document();
        for (boolean down : new boolean[] {true, false}) {
            document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(Math.round(at.x()),
                    Math.round(at.y()), 0, 0, CgMouseCodes.LEFT_BUTTON, down, 0f, down ? 1L : 2L));
            frames(3);
        }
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
        ((TextField) surface.querySelector(".new-project textfield.new-project-name")).setText(name);
        press(".new-project-kind:state(both)");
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
        button(".confirmation button", label).onPressed.emit();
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
        assertNull("nothing to ask: it has a window", surface.querySelector(".confirmation"));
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
    public void newProjectInTheWidgetsMenuAsksForAName() throws IOException {
        open("alpha");
        click(surface.querySelector("." + MenuBarView.PROJECT_CLASS));
        click(surface.querySelector(".projects-popup menuitem"));

        UIElement dialog = surface.querySelector("." + NewProjectDialog.CLASS);
        assertNotNull(dialog);
        assertTrue(dialog.box() != null && dialog.box().width() > 0);
        // The menu that opened it takes the keyboard back as it closes, and must not take it from the name
        frames(5);
        assertEquals(surface.querySelector(".new-project textfield.new-project-name"),
                surface.focus().focused());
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
    public void aPictureDroppedOnTheIconPageBecomesTheNewProjectsIcon() throws Exception {
        launch();
        press("." + WelcomeView.NEW_CLASS);
        // The sheet reached the window: a swallowed rule leaves the tile its initials' size
        assertEquals(48f, surface.querySelector(".new-project-tile ." + ProjectIcon.CLASS).box().width(), 0.5f);
        press(".new-project-tile");
        assertEquals(22f, surface.querySelector(".new-project-swatch").box().width(), 0.5f);
        assertEquals(22f, surface.querySelector(".new-project-swatch").box().height(), 0.5f);
        UIElement shownIcon = surface.querySelector(".new-project-tile ." + ProjectIcon.CLASS);
        press(".new-project-swatch.project-color-4");
        // Recoloured in place, which is what lets it fade
        assertSame(shownIcon, surface.querySelector(".new-project-tile ." + ProjectIcon.CLASS));
        assertTrue(shownIcon.hasClass("project-color-4"));
        press(".new-project-choose");
        ImagePicker picker = (ImagePicker) surface.querySelector("imagepicker");
        assertNotNull(picker);
        inside(picker, picker);
        Path wide = folder.newFile("wide.png").toPath();
        ImageIO.write(new BufferedImage(1920, 1080, BufferedImage.TYPE_INT_ARGB), "png", wide.toFile());
        dragFromOutside(picker, wide);
        await(() -> picker.hasState(ImagePicker.CHOSEN_STATE));
        UIElement form = surface.querySelector("." + NewProjectDialog.CLASS);
        UIElement over = surface.querySelector(".new-project-picture");
        assertTrue(form.hasState("covered"));
        inside(picker.querySelector(".image-picker-use"), over);
        inside(picker.querySelector(".image-picker-stage"), over);
        // It covers the window that asked for it
        assertEquals(form.box().width(), over.box().width(), 1f);
        assertEquals(Math.max(440f, form.box().height()), over.box().height(), 1f);
        assertEquals(middle(form).x(), middle(over).x(), 1f);
        assertEquals(middle(form).y(), middle(over).y(), 1f);
        UIElement dialog = form;

        press(".image-picker-use");
        await(() -> surface.querySelector("imagepicker") == null);
        assertFalse(dialog.hasState("covered"));
        inside(surface.querySelector(".new-project-create"), dialog);
        inside(surface.querySelector(".new-project-kinds"), dialog);
        inside(surface.querySelector(".new-project-identity"), dialog);
        assertTrue(surface.querySelector(".new-project-tile ." + ProjectIcon.CLASS).hasState(ProjectIcon.DRAWN_STATE));

        ((TextField) surface.querySelector(".new-project textfield.new-project-name")).setText("Alpha");
        press(".new-project-create");
        frames(20);
        BufferedImage icon = ImageIO.read(projects.resolve("alpha/.crystal/icon.png").toFile());
        assertEquals(ImageRules.ICON.maxSide(), icon.getWidth());
        assertEquals(ImageRules.ICON.maxSide(), icon.getHeight());
        assertEquals(List.of("alpha"), shown());
    }

    @Test
    public void aPictureDroppedOnTheIconMenuOpensItOnThePicturePage() throws Exception {
        launch();
        press("." + WelcomeView.NEW_CLASS);
        press(".new-project-tile");
        UIElement row = surface.querySelector(".new-project-choose");
        inside(row.querySelector(".new-project-picture-glyph"), row);
        // One line: the glyph, then the words
        float level = middle(row.querySelector(".new-project-picture-glyph")).y();
        assertEquals(level, middle(row.querySelector(".new-project-picture-label")).y(), 1.5f);
        Path wide = folder.newFile("wide.png").toPath();
        ImageIO.write(new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB), "png", wide.toFile());
        dragFromOutside(row, wide);
        frames(10);
        ImagePicker picker = (ImagePicker) surface.querySelector("imagepicker");
        assertNotNull(picker);
        await(() -> picker.hasState(ImagePicker.CHOSEN_STATE));
        assertNull(surface.querySelector(".new-project-icon-menu .new-project-choose"));
    }

    @Test
    public void aProjectIsCopiedWithItsFilesAndIcon() throws IOException {
        picture("alpha", 16);
        Files.write(projects.resolve("alpha/notes.txt"), "kept".getBytes(StandardCharsets.UTF_8));
        // Has no picture of its own, so its icon is its initials
        Files.createDirectories(projects.resolve("zed"));
        Files.write(projects.resolve("zed/a.txt"), "a".getBytes(StandardCharsets.UTF_8));
        launch();
        press("." + WelcomeView.NEW_CLASS);
        ((Dropdown) surface.querySelector(".new-project dropdown")).select(1);
        frames(20);
        UIElement chosen = surface.querySelector(".new-project dropdown .project-icon");
        assertEquals("the chosen project's icon, on the closed list", 24f, chosen.box().width(), 0.5f);
        assertEquals(24f, chosen.box().height(), 0.5f);
        Dropdown copy = (Dropdown) surface.querySelector(".new-project dropdown");
        press(".new-project dropdown");
        frames(20);
        UIElement row = (UIElement) copy.shadowRoot().querySelector(".project-icon");
        assertEquals("and on its row of the list", 24f, row.box().width(), 0.5f);
        assertEquals(24f, row.box().height(), 0.5f);
        List<?> rows = copy.shadowRoot().querySelectorAll(".project-icon");
        UIElement initial = (UIElement) ((UIElement) rows.get(rows.size() - 1)).children().get(0);
        assertEquals("initials are centred on a row", 12f, initial.box().x() + initial.box().width() / 2f, 1f);
        assertEquals(12f, initial.box().y() + initial.box().height() / 2f, 1f);
        press(".new-project dropdown");
        frames(20);
        frames(10);
        ((TextField) surface.querySelector(".new-project textfield.new-project-name")).setText("Beta");
        // A colour of its own, from the + after the swatches
        press(".new-project-tile");
        press(".new-project-custom");
        ColorSelector selector = (ColorSelector) surface.querySelector(".color-picker-dialog colorselector");
        selector.setColor(0xFF0F766E);
        frames(20);
        UIElement tinted = surface.querySelector(".new-project-tile ." + ProjectIcon.CLASS);
        assertEquals("#0F766E", tinted.variable("--project-from"));
        press(".new-project-create");
        frames(20);
        assertTrue(Files.exists(projects.resolve("beta/notes.txt")));
        String manifest = Files.readString(projects.resolve("beta/" + ProjectFolders.MANIFEST));
        assertTrue(manifest, manifest.contains(String.valueOf(ProjectFolders.customColor(0x0F766E))));
        assertNull("the picker closes with the window", surface.querySelector(".color-picker-dialog"));
        assertTrue(Files.exists(projects.resolve("beta/.crystal/icon.png")));
    }

    /** A file dragged in from another program and let go over the middle of {@code over}, as a window hands it on. */
    private void dragFromOutside(UIElement over, Path file) {
        Vector2f at = middle(over);
        CgDragDrop.Incoming drag = new CgDragDrop.Incoming() {
            @Override
            public List<String> formats() {
                return List.of(CgClipboard.FILES);
            }

            @Override
            public byte[] read(String format) {
                return (file.toUri() + "\r\n").getBytes(StandardCharsets.UTF_8);
            }

            @Override
            public float x() {
                return at.x();
            }

            @Override
            public float y() {
                return at.y();
            }

            @Override
            public int modifiers() {
                return CgModifiers.NONE;
            }
        };
        CgUiViewport viewport = CgUiViewport.open(surface, CgUiViewport.Threading.INLINE, "projects-drag");
        viewport.over(drag);
        frames(3);
        assertEquals("nothing takes it at " + at, CgDragDrop.COPY, viewport.over(drag));
        viewport.drop(drag);
        frames(3);
    }

    private void drop(UIElement target, Path file) {
        surface.input().send(target, new DragEvent.Drop(target, new ReadOnlyVec2f(new Vector2f()), target,
                new TransferFiles(List.of(file), false)));
    }

    /** Frames until {@code done}, for work that answers from another thread. */
    private void await(BooleanSupplier done) throws InterruptedException {
        for (int i = 0; i < 400 && !done.getAsBoolean(); i++) {
            Thread.sleep(10);
            frames(1);
        }
        assertTrue(done.getAsBoolean());
        frames(5);
    }

    private static Vector2f middle(UIElement part) {
        Box box = part.box();
        assertNotNull(box);
        return Transform2D.apply(box.localToWorld(), box.width() * 0.5f, box.height() * 0.5f);
    }

    private void inside(UIElement part, UIElement whole) {
        assertNotNull(part);
        Box box = part.box(), around = whole.box();
        assertNotNull(box);
        Vector2f at = Transform2D.apply(box.localToWorld(), 0, 0);
        Vector2f end = Transform2D.apply(box.localToWorld(), box.width(), box.height());
        Vector2f from = Transform2D.apply(around.localToWorld(), 0, 0);
        Vector2f to = Transform2D.apply(around.localToWorld(), around.width(), around.height());
        String where = part + " " + at + " to " + end + " in " + from + " to " + to;
        assertTrue(where, box.width() > 0 && box.height() > 0);
        assertTrue(where, at.x() >= from.x() - 1 && at.y() >= from.y() - 1);
        assertTrue(where, end.x() <= to.x() + 1 && end.y() <= to.y() + 1);
    }

    @Test
    public void renamingShowsInTheWidgetAndDeletingLeavesTheWelcomeScreen() throws IOException {
        WorkbenchApplication app = open("alpha");
        workspace.renameProject("alpha", "Orrery");
        frames(20);
        assertEquals("Orrery", ((UIText) surface.querySelector("." + MenuBarView.PROJECT_NAME_CLASS)).getText());

        assertEquals("Orrery", DesktopApplicationHost.mainOf(app).title());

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

    /** The projects a press on the editor's taskbar button brings back, with none of its windows up. */
    private List<String> resumed() {
        List<String> ids = new ArrayList<>();
        ProjectWindows.resumable(desktop.runtime(), workspace)
                .then(left -> left.forEach(each -> ids.add(each.asPath().project())));
        frames(10);
        return ids;
    }

    @Test
    public void closingAllWindowsClosesEveryProject() throws IOException {
        open("alpha");
        open("beta");
        for (Application running : new ArrayList<>(desktop.applications().running())) {
            DesktopApplicationHost.mainOf(running).frame().requestCloseWithOthers();
        }
        frames(30);
        assertEquals(List.of(), shown());
        assertEquals(List.of(), resumed());
        assertEquals(List.of("welcome"), startedAgain());
    }

    @Test
    public void quittingBringsEveryProjectBack() throws IOException {
        open("alpha");
        open("beta");
        quit();
        assertEquals(List.of("alpha", "beta"), resumed());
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

        assertEquals(List.of("alpha"), resumed());
        assertEquals(List.of("alpha"), startedAgain());
    }

    @Test
    public void aClosedProjectIsNotReopened() throws IOException {
        WorkbenchApplication alpha = open("alpha");
        windows(alpha).closeProject();
        frames(20);
        assertEquals(List.of(), resumed());
        assertEquals(List.of("welcome"), startedAgain());
    }

    @Test
    public void aClosedProjectAndItsClosedWelcomeScreenBringNothingBack() throws IOException {
        Files.createDirectories(projects.resolve("beta"));
        WorkbenchApplication alpha = open("alpha");
        windows(alpha).open("beta", "beta");
        frames(5);
        answer("This Window");
        windows(desktop.applications().running().get(0)).closeProject();
        frames(20);
        closeWindow(desktop.applications().running().get(0));
        assertEquals(List.of(), shown());

        launch();
        frames(30);
        assertEquals(List.of("welcome"), shown());
    }

    private void pressRow(String name) {
        for (UIElement row : surface.querySelectorAll(".project-row")) {
            if (((UIText) row.querySelector(".project-name")).getText().equals(name)) {
                ((Button) row).onPressed.emit();
                return;
            }
        }
        throw new AssertionError(name + " is not on the welcome screen");
    }

    // Animations on, as a player has them: a closing window is still there for a while
    @Test
    public void onlyTheProjectClosedByItsXComesBack() throws IOException {
        WindowAnimator.setEnabled(true);
        Files.createDirectories(projects.resolve("beta"));
        WorkbenchApplication alpha = open("alpha");
        windows(alpha).closeProject();
        frames(20);
        assertEquals(List.of("welcome"), shown());
        pressRow("beta");
        frames(30);
        assertEquals(List.of("beta"), shown());
        DesktopApplicationHost.mainOf(desktop.applications().running().get(0)).frame().requestClose();
        frames(30);
        assertEquals(List.of(), shown());
        assertEquals(List.of("beta"), resumed());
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
