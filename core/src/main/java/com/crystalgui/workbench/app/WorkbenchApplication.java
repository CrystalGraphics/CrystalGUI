package com.crystalgui.workbench.app;

import com.crystalgui.application.ApplicationHost;
import com.crystalgui.workbench.projects.ProjectsPopup;
import com.crystalgui.workbench.projects.ProjectWindows;
import com.crystalgui.workbench.projects.ProjectCommands;
import com.crystalgui.workbench.projects.RecentProjects;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.desktop.app.AppWindows;
import com.crystalgui.desktop.app.DesktopApplicationHost;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import com.crystalgraphics.media.CgMedia;
import com.crystalgraphics.serialization.CgDynamicOps;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.data.DataProvider;
import com.crystalgui.core.notify.Notification;
import com.crystalgui.core.notify.NotificationEvent;
import com.crystalgui.core.notify.Notifications;
import com.crystalgui.core.settings.Settings;
import com.crystalgui.core.settings.SettingsCodec;
import com.crystalgui.core.settings.SettingsLayer;
import com.crystalgui.core.settings.SettingsModel;
import com.crystalgui.core.signal.ConnectionGroup;
import com.crystalgui.core.signal.Signal;
import com.crystalgraphics.storage.config.CgConfigStorage;
import com.crystalgui.core.window.WindowPolicy;
import com.crystalgui.core.window.WindowState;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.AppContext;
import com.crystalgui.desktop.app.FloatSpace;
import com.crystalgui.desktop.window.WindowChrome;
import com.crystalgui.desktop.app.AppWindow;
import com.crystalgui.document.Document;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.data.UiDataKeys;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.workbench.Workbench;
import com.crystalgui.workbench.WorkbenchSession;
import com.crystalgui.workbench.WorkbenchSettings;
import com.crystalgui.workbench.chrome.menu.ChromeCommands;
import com.crystalgui.workbench.dock.DockGroup;
import com.crystalgui.workbench.dock.layout.DockLayout;
import com.crystalgui.workbench.dock.layout.DockLayoutCodec;
import com.crystalgui.workbench.editor.EditorService;

/**
 * <b>The runtime every workbench-shaped application shares</b> - a {@link Workbench}, the window it
 * lives in, its settings, its session, and the extensions its manifest named.
 *
 * <p>Build one from a manifest's launch factory. What is left in a product after this is a name, an
 * icon, a list of extension ids and a window title, which is the point: <b>a second application is a
 * different list, not a second class.</b></p>
 *
 * <pre>{@code
 * .launch(ctx -> WorkbenchApplication.of(ctx)
 *         .with("crystalgui:explorer", "crystalgui:problems", "crystalgui:scripting")
 *         .start())
 * }</pre>
 *
 * <p>Its window's title, icon and what its X does are the kind's ({@code window(w -> w.untitled().hideOnClose())}):
 * the host opens the window with this as its content.</p>
 *
 * <p>The chain ends in {@code start()} on purpose: the workbench and its window are built once the
 * declaration is complete, so nothing is constructed before the extension list is known and nothing is
 * mutated after the window is on screen.</p>
 *
 * <h3>Closing quits it; minimising keeps it</h3>
 *
 * <p>Its window's X quits it, as a desktop application's does: a dirty document may refuse first (the discard
 * guard), then the state is written, the window destroyed and the workbench taken down, and the next launch is a
 * fresh one. Minimised, or with the desktop closed, it keeps running with every document, the dock arrangement and
 * the undo history. {@code .policy(WindowPolicy.HIDE_ON_CLOSE)} makes the X hide it instead, the taskbar entry
 * bringing it back. A hidden main window is exempt from hidden-window eviction: a cap on hidden windows must never
 * quit a product nobody asked to quit.</p>
 *
 * <h3>Restoring waits to be told, and nothing polls</h3>
 *
 * <p>A session describes a workbench over a <em>workspace</em>, so it cannot be read until there is one
 * to key it by: the server's greeting says which workspace this is and the project listing says what is
 * on it. Both arrive as signals and the restore hangs off them, so a host does not have to know when to
 * ask - and a workspace that never connects simply leaves the workbench empty rather than hanging.</p>
 */
public class WorkbenchApplication extends UIElement
        implements Application, WindowChrome, DataProvider {

    /** {@code workbench/workbench.css} names the tag. */
    public static final Name NAME = Name.of("application");

    public static final String CONTENT_CLASS = "application-content";

    public static final String USER_SETTINGS_FILE = "settings.json";

    /**
     * The running application a command acts on.
     *
     * <p>Resolved outward from the focused element, which is what lets Save File and Save Layout be
     * registered <b>once</b> and still act on the right one of two applications open side by side. The
     * captured version could not have done it at all.</p>
     */
    public static final DataKey<WorkbenchApplication> APPLICATION =
            DataKey.create("workbenchApplication", WorkbenchApplication.class);

    /**
     * Whatever a status line should say — <b>composed here, announced elsewhere</b>.
     *
     * <p>Notification events and the workbench's own ambient text flattened into the one string a host
     * can bind. That flattening is an application's choice: a host with room for a toast area would
     * connect the two separately instead.</p>
     */
    public final Signal.Value<String> onStatus = new Signal.Value<>();

    private final ApplicationKind kind;
    private final ProjectWindows projects;
    /** Null until the workspace is named. */
    @Nullable
    private RecentProjects recent;
    private final Desktop desktop;
    private final WorkspaceClient workspace;
    private final CgConfigStorage storage;
    private final Workbench workbench;
    private final WorkbenchSession session;
    private final AppContext context;
    private boolean floating;

    /** Marked internal exactly ONCE, while empty. {@code markAsInternal()} RECURSES. */
    private final UIElement content = new UIElement();

    private final ConnectionGroup lifetime = new ConnectionGroup();

    /** The last {@link #saveLayout} result, so {@link #restoreLayout} has something to restore. */
    @Nullable
    private Object savedLayout;

    private boolean focusGiven;
    private boolean projectsAsked;

    /** Which record this application is holding, once the workspace has said who it is. */
    @Nullable
    private String sessionKey;

    private boolean disposed;

    /**
     * The surface this is on — <b>remembered, because {@code disconnected()} cannot ask</b>.
     *
     * <p>A detach queues the callback and nulls the node's document <em>before</em> the queue is
     * drained ({@code UINode}: {@code doc.queue(this::disconnected); document = null;}), so
     * {@code document()} inside {@code disconnected} answers null every time, for every node. Reading it
     * there is the shape this class inherited, and it meant the two things a departure is FOR — writing
     * the session and withdrawing the document-level data provider — both silently did nothing: the
     * editor's arrangement was never written when its screen closed, and every application ever attached
     * stayed reachable from {@code UIDocument.scopeProviders} for the life of the process.</p>
     *
     * <p>Nothing failed either way, which is why it survived: a session that is never written looks
     * exactly like one that was written and had nothing new in it.</p>
     */
    @Nullable
    private UIDocument attachedTo;

    // ── Building ────────────────────────────────────────────────────────────────────────────────

    /** Starts one from a launch. @see Builder */
    public static Builder of(AppContext context) {
        return new Builder(context);
    }

    /**
     * What a manifest declares about its own window and its own feature set.
     *
     * <p>Fluent, and terminated by {@link #start()} — one word more than the plan's sketch, and it
     * buys the thing that matters: the workbench, the extensions and the window are built <b>once</b>,
     * from a complete declaration, rather than a half-configured application being mutated after it is
     * already on screen.</p>
     */
    public static final class Builder {

        private final AppContext context;
        private final List<String> extensions = new ArrayList<>();
        @Nullable private String project;

        private Builder(AppContext context) {
            this.context = context;
        }

        /**
         * Which extensions this application enables, by id.
         *
         * <p>An id nothing contributed is a <b>logged absence</b>, never an error — the three-tier
         * degradation the language stack already follows, and what lets {@code crystalgui:scripting} be
         * listed on a host with no engine band. An extension that is contributed and not listed is
         * simply not activated.</p>
         */
        public Builder with(String... extensionIds) {
            return with(Arrays.asList(extensionIds));
        }

        public Builder with(List<String> extensionIds) {
            if (extensionIds != null) extensions.addAll(extensionIds);
            return this;
        }

        /**
         * The one project this window is over. Launching with a project's root,
         * {@code Resource.of(CgPath.of(id, ""))}, says the same; one of the two is required.
         */
        public Builder project(String id) {
            this.project = id;
            return this;
        }

        /** Builds the workbench, activates the extensions, and opens the window. */
        public WorkbenchApplication start() {
            return new WorkbenchApplication(this);
        }
    }

    protected WorkbenchApplication(Builder builder) {
        super(NAME);
        AppContext context = builder.context;
        this.context = context;
        this.kind = context.kind();
        AppWindows windows = AppWindows.of(context);
        this.desktop = windows.desktop();
        this.workspace = context.service(WorkspaceClient.class);
        this.storage = context.storage();
        setFocusPolicy(FocusPolicy.NONE);

        String project = builder.project != null ? builder.project : projectOf(context.launchedWith());
        if (project == null) {
            throw new IllegalStateException(context.kind().id() + " has no project: give the builder one, or launch"
                    + " with a project's root");
        }
        this.workbench = new Workbench(workspace.project(project), builder.extensions);
        CgMedia.warm(); // so a project's first video does not wait for the decoders
        // BOTH CHANNELS INTO ONE LINE. A notification is an event and wins the line when it arrives; the
        // ambient text is what is left showing between them.
        lifetime.add(context.notifications().onDidChange.subscribe(event -> {
            if (event.kind() == NotificationEvent.Kind.ADDED && event.notification() != null) {
                onStatus.emit(event.notification().getMessage());
            }
        }));
        // READ ON DEMAND, never carried by the signal: composing the line walks every entry, and the
        // caret readout writes on every selection change.
        lifetime.add(workbench.statusBar().onDidChange.connect(() -> {
            String text = workbench.statusBar().text();
            if (!text.isEmpty()) onStatus.emit(text);
        }));

        content.addClass(CONTENT_CLASS);
        append(content);
        content.append(workbench);
        this.projects = ProjectWindows.of(context, this, this, project);

        // THE STORE, BEFORE THE SETTINGS ARE READ. Scoped to this application by the registry, so two
        // products on one desktop do not write each other's settings.json (D20).
        workbench.useConfig(storage);
        // AND WHAT A USER MAKES WITH AN EXTENSION, which is neither this application's nor one workspace's.
        workbench.useExtensionStores(context.runtime()::extensionStore);
        // AND THE CACHE ROOT IN THE SAME BREATH, because extensions activate while the workbench is
        // being built and ask for their cache directory as they do -- a root supplied after this line
        // is a root nobody ever sees. @see Workbench#useCache
        workbench.useCache(context.cache());
        // THE WORKSPACE'S OWN STORE IS NOT SET HERE. A backup, a history and a session belong to one
        // WORKSPACE, and which workspace this is arrives with the server's greeting -- see
        // restoreWhenReady, which is where all three are given their store.
        this.session = new WorkbenchSession(workbench);
        loadSettings();

        String iconName = kind.icon();
        if (iconName != null) {
            // AND WHATEVER THIS DOCK TEARS OUT WEARS IT TOO: a tab dragged into a window of its own is still this product.
            workbench.dock().setTornWindowIcon(iconName);
        }
        // AND WHOSE IT IS, which keeps a torn-out tab's taskbar entry beside this product's windows.
        workbench.dock().setTornWindowApplication(kind);

        // THE RESTORE HANGS OFF THE WIRE, not off a host's latch. Both signals fire again on a
        // reconnect, which is what makes rejoining a DIFFERENT server read that server's record --
        // the static "have I asked yet" flag this replaces was per PROCESS, so the project list was
        // asked for at most once per game session however many worlds were joined afterwards.
        lifetime.add(whileConnected(this::coverWhileRestoring));
        lifetime.add(workspace.onDidGreet.connect(hello -> askForProjects()));
        lifetime.add(workbench.projects().onDidChangeProjects().connect(this::restoreWhenReady));
        projects.preference(() -> ProjectWindows.OpenIn.valueOf(workbench.resolve(WorkbenchSettings.OPEN_PROJECTS_IN)),
                chosen -> settingsHost().set(WorkbenchSettings.EDITED_AT, WorkbenchSettings.OPEN_PROJECTS_IN,
                        chosen.name()));
        workbench.menuBar().setProjectMenu(widget -> ProjectsPopup.show(widget, projects));
        lifetime.add(workspace.onDidChangeProjects().connect(this::leaveAGoneProject));
        lifetime.add(workbench.projects().onDidChangeProjects().connect(this::retitle));
        lifetime.add(workbench.dock().onDidChangeActivePanel.connect(panel -> retitle()));
        // A RESTORE WAITS ON LISTINGS, which arrive over several frames -- a folder cannot be expanded
        // before the listing revealing it lands. Retried per LISTING rather than per frame: fewer
        // attempts, and every one at a moment when the answer may actually have changed.
        lifetime.add(workbench.projects().onDidLoadListing().connect(directory -> session.tick()));
        // ONLY IF THE SERVER HAS ALREADY SPOKEN. A workspace is shared and outlives every application on
        // it, so one launched onto a wire that greeted long ago will never see `onDidGreet` again and has
        // to ask now; one launched before the greeting must NOT, and that is not merely tidiness --
        // `WorkspaceTreeSource` records that a listing asked too early "is thrown away with no error at
        // all", and the outstanding call holds its continuation, so an application disposed before the
        // reply landed stayed reachable through the client's in-flight table.
        if (workspace.hasGreeted()) askForProjects();

    }

    // ── Application ─────────────────────────────────────────────────────────────────────────────

    @Override
    public UIElement content() {
        return this;
    }

    /**
     * ITS FLOATS ARE WINDOWS OF THE DESKTOP, owned by its main window, so once that window is up: a tool window or a
     * torn-out tab can leave it while what they show stays in this application's document.
     */
    @Override
    public void shown() {
        retitle();
        if (floating) return;
        AppWindow main = DesktopApplicationHost.mainOf(this);
        if (main == null) return;
        floating = true;
        workbench.useFloats(FloatSpace.of(AppWindows.of(context), main));
    }

    @Override
    public void activated() {
        if (recent != null && !disposed) recent.focused(workbench.project().id());
    }

    /** The projects with a window now. */
    private List<String> openProjects() {
        List<String> open = new ArrayList<>();
        for (Application running : desktop.applications().running(kind)) {
            if (running instanceof WorkbenchApplication editor) open.add(editor.workbench().project().id());
        }
        open.add(workbench.project().id());
        return open;
    }

    /** Which project and file, on the taskbar and the switcher: the caption draws the menu bar, not this. */
    private void retitle() {
        AppWindow main = DesktopApplicationHost.mainOf(this);
        if (main == null) return;
        String name = workbench.project().info().displayName();
        Resource active = workbench.activeResource();
        String title = active == null ? name : name + " \u2013 " + active.name();
        if (!title.equals(main.title())) main.title(title);
    }

    private boolean anotherEditorRuns() {
        for (Application running : desktop.applications().running(kind)) {
            if (running != this && running instanceof WorkbenchApplication) return true;
        }
        return false;
    }

    /** A window whose project was deleted becomes the welcome screen. */
    private void leaveAGoneProject() {
        projects.list(entries -> {
            String id = projects.project();
            if (!disposed && entries.stream().noneMatch(entry -> entry.id().equals(id))) projects.closeProject();
        });
    }

    /** Whether {@code resource} is this window's to show: anything but another project's. */
    @Override
    public boolean claims(Resource resource) {
        String id = projectOf(List.of(resource));
        return id == null || workbench.project().id().equals(id);
    }

    /** The project the first of {@code resources} is in, or null. */
    @Nullable
    public static String projectOf(List<Resource> resources) {
        if (resources.isEmpty() || !resources.get(0).isProject()) return null;
        return resources.get(0).asPath().project();
    }

    @Override
    public boolean open(Resource resource) {
        if (resource == null) return false;
        // A project's root is what the window already shows
        if (!resource.isProject() || !resource.asPath().segments().isEmpty()) workbench.open(resource);
        context.runtime().host().activate(this);
        return true;
    }

    public Workbench workbench() {
        return workbench;
    }

    public WorkspaceClient workspace() {
        return workspace;
    }

    public WorkbenchSession session() {
        return session;
    }

    // ── The tree ────────────────────────────────────────────────────────────────────────────────

    @Override
    public Object getData(DataKey<?> key) {
        if (key == APPLICATION) return this;
        if (key == ProjectWindows.KEY) return projects;
        // THE STORE SETTINGS ARE WRITTEN TO, which is this element's and not the window root's.
        if (key == UiDataKeys.SETTINGS_HOST) return settingsHost();
        return null;
    }

    /** Names this application at the window level too — {@code Mod+S} is pressed with nothing focused
     * as often as not. Same reason {@code Workbench} does it; see {@code DataContext}. */
    @Override
    protected void connected() {
        super.connected();
        UIDocument document = document();
        if (document == null) return;
        attachedTo = document;
        document.addDataProvider(this);
        // AND THE APPEARANCE AXES, REPLAYED NOW THAT THERE IS A DOCUMENT TO INSTALL THEM ON.
        // `WorkbenchSettings.apply` reaches the style engine through `workbench.document()`, and it is
        // called from `loadSettings` while this application is still being built -- long before it is
        // added to anything. Asked once too early, replayed on arrival; idempotent by contract.
        WorkbenchSettings.apply(workbench);
        // FOCUS ONCE THERE IS SOMETHING TO GIVE IT TO. An application decides where focus starts, and
        // with none the palette opens almost entirely dimmed -- every `enabledWhen` walks up from the
        // focused element and reports unavailable. Owned by this element, so it stops when it leaves.
        document.scheduler().every(this, (delta, self) -> {
            giveInitialFocus();
            if (focusGiven) self.disconnect();
        });
        if (arrangementChanged) armAutosave();
    }

    /**
     * <p>OFF SCREEN IS THE MOMENT TO WRITE, and the application is what knows it — not the host. A
     * screen closing detaches the compositor, which detaches everything on it, so this fires without
     * any platform having to remember.</p>
     */
    @Override
    protected void disconnected() {
        UIDocument leaving = attachedTo;
        attachedTo = null;
        // NOT WHILE QUITTING: dispose() writes the state first, deliberately, because by the time this
        // callback runs the surface has already been detached and there is nothing left to measure. A
        // second write here would be the same record with a zero-sized viewport in it.
        if (leaving != null && !disposed) {
            saveState(leaving);
        }
        if (leaving != null) leaving.removeDataProvider(this);
        super.disconnected();
    }

    /**
     * The verbs every workbench application offers — saving, and the layout.
     *
     * <p>Once per class, and they resolve their subject from the data context, so two applications on
     * one desktop each save their own.</p>
     */
    @Override
    protected void registerCommands(Commands registry) {
        WorkbenchApplicationCommands.register();
        ProjectCommands.register();
        ChromeCommands.register();
    }

    /**
     * The main menu bar — offered to whatever window this application is put in.
     *
     * <p>Client-side decorations: an application inside a {@code WindowFrame} would otherwise have two
     * headers stacked on each other, the window's caption and its own menu row. The bar is
     * <b>moved</b> into the caption rather than duplicated or hidden.</p>
     */
    @Override
    @Nullable
    public UIElement captionChrome() {
        return workbench.menuBar();
    }

    /** What its extensions put beside the window's buttons. @see com.crystalgui.workbench.WorkbenchContext#addToTitleBar */
    @Override
    @Nullable
    public UIElement captionActions() {
        return workbench.titleActions();
    }

    // ── Focus ───────────────────────────────────────────────────────────────────────────────────

    /**
     * Hands focus to the dock once there is a group to hand it to. Idempotent.
     *
     * <p>{@code requestPointerFocus}, never {@code requestFocus}: the latter is PROGRAMMATIC and
     * therefore rings, so the application would open with a focus outline nobody asked for.</p>
     */
    public void giveInitialFocus() {
        if (focusGiven) return;
        UIDocument surface = document();
        if (surface == null) return;
        // NOT WHILE THE DOCK IS ALREADY ARRANGING IT. A restore ends by opening the file that was in
        // front, which asks the dock for focus and then WAITS -- the view is still being read. Landing
        // on the group here both pre-empts that and kills it, since the request stands down the moment
        // the keyboard is somewhere else; the symptom was an active editor that came back cold while
        // the last tool window the restore happened to build held the keyboard, so the status readouts
        // and every panel that follows focus were about the wrong thing until a tab was clicked.
        if (workbench.dock().hasPendingFocus()) return;
        DockGroup group = workbench.dock().activeGroup();
        if (group == null) return;
        if (surface.focus().focused() == null) {
            surface.focus().requestPointerFocus(group);
        }
        focusGiven = true;
    }

    // ── Persistence ─────────────────────────────────────────────────────────────────────────────

    /** The user layer, read into the ROOT scope so it applies to every panel. @see WorkbenchSettings */
    public void loadSettings() {
        SettingsModel loaded = SettingsCodec.fromJson(storage.read(USER_SETTINGS_FILE));
        settingsHost().replaceLayer(SettingsLayer.USER, loaded.asMap());
        WorkbenchSettings.install(workbench, settingsHost());
        // Written on change rather than only at shutdown. A settings window that applies immediately
        // and saves only on a clean exit loses everything to a crash, and the file is a few hundred
        // bytes. VS Code writes settings.json the same way.
        lifetime.add(settingsHost().onChanged.connect(change -> {
            if (change.layer() == SettingsLayer.USER) saveSettings();
        }));
    }

    public void saveSettings() {
        if (!storage.isWritable()) return;
        storage.write(USER_SETTINGS_FILE, SettingsCodec.toJson(settingsHost().layer(SettingsLayer.USER)));
    }

    /**
     * The scope settings live in: this element, which is the outermost thing every panel resolves
     * through.
     *
     * <p>Not the workbench's own store. Settings resolve <em>outward</em>, so a value written on the
     * workbench would be invisible to anything outside it.</p>
     */
    public Settings settingsHost() {
        return settings();
    }

    /** Writes everything this application is responsible for keeping — its session and its settings. */
    public void saveState() {
        saveState(document());
    }

    private void saveState(@Nullable UIDocument surface) {
        workbench.documents().flushBackups();
        // A SAVE ASKED FOR AND NOT MADE SAYS WHY. Each of these is right to skip -- no key means the workspace never
        // answered, so there is no session to write over -- and each looked, from outside, like saving did nothing.
        if (sessionKey == null) {
            CrystalGuiCore.LOGGER.info("[session] {} not saved: the workspace never named it", kind.id());
            return;
        }
        if (surface == null) return;
        Box box = surface.box();
        if (box == null) {
            CrystalGuiCore.LOGGER.info("[session] {} not saved: its surface is not laid out", kind.id());
            return;
        }
        try {
            session.save(sessionKey, (int) box.width(), (int) box.height());
            CrystalGuiCore.LOGGER.info("[session] {} saved as {}", kind.id(), sessionKey);
        } catch (RuntimeException failed) {
            // NOT RETHROWN: this runs on the way out, and a throw here skipped the rest of quitting.
            CrystalGuiCore.LOGGER.error("[session] {} not saved: writing it failed", kind.id(), failed);
        }
        saveSettings();
    }

    private void askForProjects() {
        if (projectsAsked || disposed) return;
        projectsAsked = true;
        // "NEVER ASKED", "asked and dropped", "refused" and "answered with nothing" all look like an
        // empty panel, so a refusal un-latches and the next greeting asks again.
        workbench.projects().loadProjects(this::restoreWhenReady, () -> projectsAsked = false);
    }

    /**
     * Restores the arrangement once the workspace can be named, and once only.
     *
     * <p>Keyed by <b>(application id, workspace identity)</b> — §4.9. Not by a project: a session record
     * describes a <em>workbench</em>, whose tabs may come from any project, so one record per project
     * over one dock would restore N layouts onto one screen. It was merely <em>named</em> after a
     * project because every client held a constant.</p>
     */
    private void restoreWhenReady() {
        if (sessionKey != null || disposed) return;
        List<CgPath> roots = workbench.projects().roots();
        if (roots.isEmpty()) return;
        // THE WORKSPACE CAN BE NAMED, WHICH IS WHAT EVERYTHING BELOW WAS WAITING FOR. Its store is a
        // directory of its own, so a client that has joined ten servers keeps ten sets of unsaved work
        // rather than one shared pile -- and the record inside it is named after the APPLICATION,
        // because the directory has already said which workspace this is.
        CgConfigStorage mine = desktop.runtime().workspaceStore(identityFor(workspace));
        // A project's window keeps its own arrangement; the unsaved work beside it is the workspace's
        String project = workbench.project().id();
        sessionKey = kind.id() + "." + project;
        // BACKUPS AND HISTORY TOO, and not before now: the desktop's connection binding used to set a store
        // here that every workspace shared.
        // The greeting files them itself where the desktop knows how (Workspace#useStores); this is the fallback.
        if (workspace.backup() == null) workspace.setStorage(mine);
        session.useStorage(mine);
        // REMEMBERED EVEN WHEN THE RESTORE IS DECLINED. Turning session restore off means "do not put
        // the last arrangement back", never "stop recording this one".
        if (workbench.resolve(WorkbenchSettings.RESTORE_SESSION)) session.restore(sessionKey);
        // UNSAVED WORK IS NOT PART OF "the last arrangement", and is not gated on wanting it back.
        // "Do not reopen my tabs" is a setting about a layout; "throw away what I never saved" is
        // not the same sentence, and reading one as the other loses somebody's work silently.
        // SUBSCRIBED BEFORE THE RESTORE, or the first document is put back before anything is
        // listening -- the restore is asynchronous per file but the subscription is not.
        lifetime.add(workbench.editors().onDidRestoreUnsavedWork.connect(this::announceRestored));
        recent = new RecentProjects(mine);
        recent.opened(project);
        recent.showing(openProjects());
        // Told it was in front before there was a record to write it to
        AppWindow main = DesktopApplicationHost.mainOf(this);
        if (main != null && main.frame().isActive()) recent.focused(project);
        recent.reopening(workbench.resolve(WorkbenchSettings.REOPEN_PROJECTS));
        workbench.editors().restoreUnsavedWork(
                resource -> !resource.isProject() || resource.asPath().project().equals(project));
        watchArrangement();
    }

    /** The longest the loading view waits for the last arrangement: a workspace that never answers is shown as it is. */
    private static final float RESTORE_WAIT = 5f;

    private boolean restored;
    private float restoringFor;

    /** Holds the loading view until the last arrangement is back, so no window shows without its files. */
    private Connection coverWhileRestoring() {
        UIDocument at = document();
        if (restored || at == null) return Connection.DISCONNECTED;
        return at.scheduler().every(this, (delta, self) -> {
            restoringFor += delta;
            restored = restoringFor >= RESTORE_WAIT
                    || sessionKey != null && !workbench.editors().isLoading();
            boolean covered = !restored;
            ApplicationHost host = context.runtime().host();
            host.execute(() -> host.loading(this, covered));
            if (restored) self.disconnect();
        });
    }

    /** Seconds a change waits before the session is written, so a drag or a run of closes is one write. */
    private static final float AUTOSAVE_DELAY = 1f;

    private boolean arrangementChanged;
    /** The wait after the last change before the session is written. */
    private Connection autosaveDelay = Connection.DISCONNECTED;

    /**
     * Writes the session soon after the arrangement changes, as well as when the application quits: a client that is
     * closed without quitting its applications keeps what was done. Subscribed after the restore, so putting the
     * last arrangement back does not rewrite it.
     */
    private void watchArrangement() {
        lifetime.add(workbench.dock().onDidChangeLayout.connect(this::arrangementChanged));
        lifetime.add(workbench.toolWindowManager().onDidChangePlacement.connect(id -> arrangementChanged()));
        lifetime.add(workbench.editors().onDidOpen.connect(tab -> arrangementChanged()));
        lifetime.add(workbench.editors().onDidClose.connect(tab -> arrangementChanged()));
        lifetime.add(workbench.editors().onDidChangeActive.connect(tab -> arrangementChanged()));
    }

    private void arrangementChanged() {
        arrangementChanged = true;
        armAutosave();
    }

    /** Waits the delay again from now; a change made while detached waits from the next attach. */
    private void armAutosave() {
        autosaveDelay.disconnect();
        UIDocument document = document();
        if (document != null) autosaveDelay = document.scheduler().after(this, AUTOSAVE_DELAY, this::autosave);
    }

    /** Writes the session, the arrangement having been still for the delay. */
    private void autosave() {
        if (!arrangementChanged || disposed || sessionKey == null) return;
        arrangementChanged = false;
        UIDocument surface = document();
        Box box = surface == null ? null : surface.box();
        if (box == null) return;
        try {
            session.save(sessionKey, (int) box.width(), (int) box.height());
        } catch (RuntimeException failed) {
            CrystalGuiCore.LOGGER.error("[session] {} not saved: writing it failed", kind.id(), failed);
        }
    }

    /**
     * Says that a file came back modified, and offers the way out.
     *
     * <p>Without this a restore is silent: the file opens with a marker the author did not put there,
     * and "my editor thinks this file is modified and it isn't" is indistinguishable from a bug in the
     * dirty state — which is exactly how it was reported. VS Code can be silent about it because you
     * left the file dirty yourself and remember doing so.</p>
     *
     * <p><b>Discard is a real action, not a dismissal.</b> Telling somebody their file holds changes
     * they do not recognise, and leaving them to work out that the way back is to close the tab without
     * saving, is worse than saying nothing: it names a problem and hides the remedy. This reverts to
     * what is on disk and drops the backup, so the next launch is clean.</p>
     */
    private void announceRestored(EditorService.Restored restored) {
        Resource resource = restored.resource();
        if (restored.fileAlsoChanged()) {
            // A WARNING, and it names the consequence rather than the mechanism. Saving is not blocked
            // and must not be -- the work is the author's to keep -- but it will be refused and turned
            // into a merge, and learning that at the moment of saving is learning it too late.
            Notifications.show(Notification.warning("Restored unsaved changes")
                    .withDetail(resource.name() + " has changes from a previous session, and the file "
                            + "itself has changed since. Saving will ask you to merge.")
                    .withAction("Discard", () -> discardRestored(resource)));
            return;
        }
        Notifications.show(Notification.info("Restored unsaved changes")
                .withDetail(resource.name() + " has changes from a previous session that were never "
                        + "saved. Save it to keep them.")
                .withAction("Discard", () -> discardRestored(resource)));
    }

    /** Back to the file on disk, and the backup with it. @see #announceRestored */
    private void discardRestored(Resource resource) {
        Document document = workbench.documents().get(resource);
        // BOTH, and in this order. Reverting alone leaves the backup on disk, so the same work is
        // offered again on the next launch and the notification comes back with it.
        if (document != null) workbench.documents().revert(document);
        workbench.documents().discardBackup(resource);
    }

    /**
     * Which workspace this is: the name of the directory its arrangement, unsaved work and recent projects live in.
     * The id the server greets with, or one name for a server that gives none.
     */
    public static String identityFor(WorkspaceClient workspace) {
        String identity = workspace.server().workspaceId();
        return identity.isEmpty() ? "local" : identity;
    }

    // ── Layout ──────────────────────────────────────────────────────────────────────────────────

    /**
     * Serialises the pane arrangement.
     *
     * <p>Reads the divider positions back out of the widgets first, or the blob records the weights the
     * layout was <em>built</em> with rather than the ones on screen.</p>
     */
    public <T> T saveLayout(CgDynamicOps<T> ops, int screenWidth, int screenHeight) {
        workbench.dock().pullWeightsIntoLayout();
        T encoded = DockLayoutCodec.encode(workbench.dock().layout(), ops, screenWidth, screenHeight);
        savedLayout = encoded;
        return encoded;
    }

    /** Restores whatever {@link #saveLayout} last produced. False when there is nothing to restore or
     * the codec refuses the blob — a normal outcome, not an error path. */
    @SuppressWarnings("unchecked")
    public <T> boolean restoreLayout(CgDynamicOps<T> ops) {
        if (savedLayout == null) return false;
        DockLayout restored = DockLayoutCodec.decode((T) savedLayout, ops, workbench.panels());
        if (restored == null) return false;
        workbench.dock().setLayout(restored);
        return true;
    }

    // ── Quitting ────────────────────────────────────────────────────────────────────────────────

    /**
     * Quits it: the state written, the window destroyed, the workbench taken down, and the desktop told.
     *
     * <p>Not what closing the window does — see the class note. Idempotent, because a host taking a
     * desktop down destroys every window and one of them is this one.</p>
     */
    @Override
    public void dismissed() {
        // Closed while other windows stay, it isn't opened again; the last one is what comes back
        if (recent != null && anotherEditorRuns()) recent.closed(workbench.project().id());
    }

    // Closing every window is closing every project, the last one too
    @Override
    public void dismissedWithOthers() {
        if (recent != null) recent.closed(workbench.project().id());
    }

    @Override
    public void dispose() {
        if (disposed) return;
        disposed = true;
        // Closed by its X, the window detached this before it was destroyed, which wrote the state
        // (disconnected): a second write now would measure nothing
        AppWindow main = DesktopApplicationHost.mainOf(this);
        if (main != null && main.state() != WindowState.DESTROYED) saveState();
        if (recent != null) recent.reopening(workbench.resolve(WorkbenchSettings.REOPEN_PROJECTS));
        lifetime.disconnectAll();
        // Forgetting destroys the main window, which detaches this element and fires `disconnected` -- so the state
        // above is written BEFORE it, deliberately: by then there is no document left to measure.
        desktop.applications().forget(this);
        workbench.dispose();
    }
}
