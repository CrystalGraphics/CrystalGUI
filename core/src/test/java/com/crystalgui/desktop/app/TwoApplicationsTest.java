package com.crystalgui.desktop.app;

import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.Application;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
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
import com.crystalgui.app.crystaleditor.CrystalEditor;
import com.crystalgui.app.shadergraph.ShaderGraphContribution;
import com.crystalgui.core.dispose.Disposer;
import com.crystalgui.core.notify.Notification;
import com.crystalgui.core.notify.StatusBarAlignment;
import com.crystalgui.core.notify.StatusBarEntry;
import com.crystalgraphics.storage.config.CgConfigStorage;
import com.crystalgraphics.storage.config.CgInMemoryConfigStorage;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.motion.WindowAnimator;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.document.DocumentKind;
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

/**
 * <b>Two applications on one desktop</b> — W7's acceptance, stated as the thing the tree could not do.
 *
 * <p>Before this there was no such concept: an application was a class a host constructed and held in a
 * static, so "which applications are running" had no answer and there was room in the field for exactly
 * one. The claim W7 makes is that <b>a second product is a second manifest naming a different list of
 * extension ids</b> — not a second shell, not a second dock, and nothing a host has to remember.</p>
 *
 * <h3>What each assertion is guarding</h3>
 *
 * <ul>
 *   <li><b>Separate status bars</b> — D4. One line of text cannot serve two products, and the static it
 *       used to be was a shortcut from when there was one window.</li>
 *   <li><b>One notification centre</b> — D3. Every OS has exactly one and it is inside no application,
 *       which is why {@code Notifications} is the one thing here that stays process-wide.</li>
 *   <li><b>Different feature sets</b> — the whole point of the id list. The counter-control matters more
 *       than the positive: an implementation that activated everything for everybody would satisfy
 *       "the editor has an inspector" perfectly.</li>
 *   <li><b>Grouped in the taskbar</b> — D5, {@code AppUserModelID}. Windows of one product stay
 *       together whatever order they were opened in.</li>
 * </ul>
 */
public class TwoApplicationsTest {

    private static final String PROJECT = "scratch";

    /** A second product over the same engine: the same window, a shorter list. */
    private static final ApplicationKind GRAPHS_ONLY = ApplicationKind.define("test:graphs").title("Graphs").multiInstance().needs(WorkspaceClient.class)
            .icon("crystalgui:symbols/package")
            .opens(DocumentKind.FilePatterns.extension("shadergraph"))
            .launch(context -> WorkbenchApplication.of(context).project(PROJECT)
                    .with("crystalgui:shadergraph")
                    .start()).build();

    /** A type nothing else on the classpath claims. @see #openWithIsAnsweredFromTheManifestBeforeAnythingIsLaunched */
    private static final ApplicationKind ONLY_MINE = ApplicationKind.define("test:only-mine").title("Only Mine").multiInstance().needs(WorkspaceClient.class)
            .opens(DocumentKind.FilePatterns.extension("twoapps"))
            .launch(context -> WorkbenchApplication.of(context).project(PROJECT).start()).build();

    /** A third with no features at all — the counter-control for "did the list do anything". */
    private static final ApplicationKind BARE = ApplicationKind.define("test:bare").title("Bare").multiInstance().needs(WorkspaceClient.class)
            .launch(context -> WorkbenchApplication.of(context).project(PROJECT).start()).build();

    private CgInMemoryTransport<Object>[] link;
    private CgProtocolConnection<Object> serverEnd;
    private CgProtocolConnection<Object> clientEnd;
    private WorkspaceClient workspace;
    private UIDocument surface;
    private Desktop desktop;
    private CgConfigStorage storage;
    private boolean animationsWere;

    @Before
    public void openDesktop() {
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

        // ANIMATIONS OFF, and it is load-bearing rather than tidiness: with them on, a destroyed
        // window's taskbar entry collapses over several frames and the strip goes on holding the frame
        // until it finishes -- and a test runs no frames, so the entry, its window and the application
        // inside it would stay in the heap for ever. "Animations off" turns off the WAITING too, which
        // is what makes every teardown here synchronous. @see WindowAnimator
        animationsWere = WindowAnimator.isEnabled();
        WindowAnimator.setEnabled(false);

        surface = new UIDocument();
        desktop = Desktop.of(surface);
        storage = new CgInMemoryConfigStorage();
    }

    @After
    public void closeDesktop() {
        for (Application running : desktop.applications().running()) running.dispose();
        // AND THE THEME, because installing one MUTATES SHIPPED SHEETS. `WorkbenchSettings.apply`
        // substitutes the active theme's variables into `StyleSheet.DEFAULT` itself -- a process-wide
        // object -- so an application left running leaves every later test in this worker computing
        // colours from a themed user-agent sheet. `ConfigKitTest` is where that lands: two of its
        // colour assertions fail in the suite and pass in isolation, which is the shape this file's own
        // javadoc predicted before an application ever attached to a document.
        UiThemeManager.getInstance().resetForTesting();
        InspectorRegistry.resetForTesting();
        ProjectSourcesRegistry.resetForTesting();
        Disposer.resetForTesting();
        CgProtocols.resetForTesting();
        WindowAnimator.setEnabled(animationsWere);
    }

    private WorkbenchApplication launch(ApplicationKind kind) {
        desktop.applications().install(kind);
        Application launched = desktop.applications().launch(kind, workspace, storage);
        assertNotNull("'" + kind.id() + "' refused to launch", launched);
        return (WorkbenchApplication) launched;
    }

    @Test
    public void twoApplicationsRunOnOneDesktopWithSeparateStatusBarsAndOneNotificationCentre() {
        WorkbenchApplication graphs = launch(GRAPHS_ONLY);
        WorkbenchApplication bare = launch(BARE);

        assertEquals("both are running", 2, desktop.applications().running().size());
        assertNotSame("two windows, not one", DesktopApplicationHost.mainOf(graphs), DesktopApplicationHost.mainOf(bare));

        // D4. One line of text cannot serve two products.
        assertNotSame("the two share a status bar, so whatever either says overwrites the other",
                graphs.workbench().statusBar(), bare.workbench().statusBar());
        int bareEntries = bare.workbench().statusBar().size();
        graphs.workbench().statusBar().addEntry(
                StatusBarEntry.of("probe", "from the graphs"), "probe", StatusBarAlignment.LEFT);
        assertTrue("the entry did not land on the bar it was written to",
                graphs.workbench().statusBar().text().contains("from the graphs"));
        assertEquals("the other application's bar took the entry too, so one line of text is serving "
                        + "two products", bareEntries, bare.workbench().statusBar().size());

        // D3. One centre, and it is the desktop's -- which is why it is the one thing here that stays
        // process-wide: every OS has exactly one and it is inside no application.
        int before = desktop.runtime().notifications().history().size();
        desktop.runtime().notifications().show(Notification.info("something happened"));
        assertEquals("a notification landed in more than one place, or in none",
                before + 1, desktop.runtime().notifications().history().size());
    }

    /**
     * The list of ids is what a manifest is for.
     *
     * <p>The counter-control is the second half: an engine that activated everything contributed,
     * whatever the manifest said, satisfies "the graph product has the graph kind" perfectly.</p>
     */
    @Test
    public void eachApplicationGetsOnlyTheExtensionsItsManifestNamed() {
        // The bare one first: file types are the process's, so what the graph product contributes is
        // visible to it once that product runs, and the counter-control is the time before.
        WorkbenchApplication bare = launch(BARE);
        Resource graph = Resource.of(PROJECT, "a.shadergraph");
        // BY ID, never "is there a kind at all": a workbench registers a fallback text kind, so
        // `forResource` answers for every extension nobody claimed and an assertion on null would pass
        // against a build where the manifest's list did nothing whatever.
        assertNotEquals("an application that named no extensions was given one anyway, so the list is "
                        + "decoration and every product ships every feature",
                ShaderGraphContribution.GRAPH_TYPE, bare.workbench().kinds().forResource(graph).id());

        WorkbenchApplication graphs = launch(GRAPHS_ONLY);
        assertEquals("the graph product named crystalgui:shadergraph and did not get it",
                ShaderGraphContribution.GRAPH_TYPE, graphs.workbench().kinds().forResource(graph).id());
        assertEquals("a file type is the process's: every application opens it while its owner runs",
                ShaderGraphContribution.GRAPH_TYPE, bare.workbench().kinds().forResource(graph).id());

        graphs.workbench().kinds().removeOwner(graphs.workbench().owner());
        assertNotEquals("and it leaves with its owner",
                ShaderGraphContribution.GRAPH_TYPE, bare.workbench().kinds().forResource(graph).id());
    }

    /**
     * <b>The acceptance for discovery: a product this repository ships is on every desktop, and no host
     * asked for it.</b>
     *
     * <p>Which is the whole of what the change bought. Three hosts each called
     * {@code CrystalEditor.install(...)} and a fourth would have had to remember; a mod's own
     * application could not be in that list at all, because the list was in code it does not own. The
     * fixture below installs its own kinds and never mentions the editor.</p>
     */
    @Test
    public void theShippedEditorIsOfferedWithNoHostCodeAtAll() {
        assertNotNull("nothing installed CrystalEditor, so the desktop offers whatever the loader "
                        + "remembered rather than what is on the classpath",
                desktop.applications().byId(CrystalEditor.ID));
    }

    /**
     * D19/LaunchServices: answerable from the manifests, with nothing running.
     *
     * <p><b>An extension only THIS manifest claims</b>, because the shipped editor declares
     * {@code .shadergraph} too and is discovered into every registry — so asking about that one tests
     * installation order rather than the lookup. Two products claiming a type is the ordinary case and
     * the first installed wins; what has to be true here is that a declaration is found at all and that
     * an undeclared type finds nobody.</p>
     */
    @Test
    public void openWithIsAnsweredFromTheManifestBeforeAnythingIsLaunched() {
        desktop.applications().install(ONLY_MINE);
        assertSame("a manifest that declares the extension did not answer for it", ONLY_MINE,
                desktop.applications().handlerFor(Resource.of(PROJECT, "a.twoapps")));
        assertNull("something claimed a file no manifest mentions",
                desktop.applications().handlerFor(Resource.of(PROJECT, "a.zip")));
        assertTrue("installing launched something", desktop.applications().running().isEmpty());
    }

    /**
     * D5: the taskbar groups by application, and by FIRST appearance.
     *
     * <p>Interleaved on purpose — two products opening a window each, alternately. Grouping that
     * happened to work on {@code A, A, B} would be indistinguishable from no grouping at all.</p>
     */
    @Test
    public void theTaskbarKeepsOneApplicationsWindowsTogether() {
        WorkbenchApplication graphs = launch(GRAPHS_ONLY);
        WorkbenchApplication bare = launch(BARE);
        WindowFrame secondGraphWindow = desktop.addWindow(new WindowFrame("Graph 2"));
        secondGraphWindow.setApplication(GRAPHS_ONLY);

        List<WindowFrame> strip = desktop.windowManager().registry().taskbarOrder();
        assertEquals(List.of(DesktopApplicationHost.mainOf(graphs).frame(), secondGraphWindow, DesktopApplicationHost.mainOf(bare).frame()), strip);
    }

    /**
     * D17: a hidden main window is the application running in the background.
     *
     * <p>Evicting one would <em>quit</em> a product nobody asked to quit — silently, because seven other
     * windows happened to be hidden. Quitting is {@link Application#dispose()}: recorded, never inferred
     * from a cap.</p>
     */
    @Test
    public void anApplicationsMainWindowIsNotEvicted() {
        WorkbenchApplication graphs = launch(GRAPHS_ONLY);
        DesktopApplicationHost.mainOf(graphs).frame().hide();

        desktop.windowManager().registry().setHiddenCap(0);
        desktop.windowManager().registry().evictIfNeeded();

        assertTrue("the application's main window was evicted, which quit a product silently",
                desktop.windowManager().registry().windows().contains(DesktopApplicationHost.mainOf(graphs).frame()));
        assertEquals("...and the application went with it", 1, desktop.applications().running().size());
    }

    /** Single-instance: a second launch activates the one that is running, and takes its argument. */
    @Test
    public void aSecondLaunchOfASingleInstanceApplicationActivatesTheFirst() {
        ApplicationKind single = ApplicationKind.define("test:single").title("Single").needs(WorkspaceClient.class)
                .launch(context -> WorkbenchApplication.of(context).project(PROJECT).start()).build();
        WorkbenchApplication first = launch(single);
        Application again = desktop.applications().launch(single, workspace, storage);

        assertSame("a second window opened over the same documents and the same session record",
                first, again);
        assertEquals(1, desktop.applications().running().size());
    }
}
