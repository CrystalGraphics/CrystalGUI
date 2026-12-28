package com.crystalgui.application;

import com.crystalgui.core.command.Commands;
import com.crystalgui.core.settings.UserSettings;
import java.util.function.LongSupplier;
import java.nio.file.Path;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import com.crystalgraphics.net.protocol.CgProtocolConnection;
import com.crystalgraphics.storage.config.CgConfigStorage;
import com.crystalgraphics.storage.config.CgLocalConfigStorage;
import com.crystalgui.core.notify.NotificationService;
import com.crystalgui.core.settings.UserSettingsStore;
import com.crystalgui.core.signal.Signal;
import com.crystalgui.core.storage.CrystalGuiStorage;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.ui.dom.UIDocument;
import java.util.concurrent.Executor;
import java.util.Objects;
import com.crystalgraphics.job.CgHostThread;

/**
 * Where applications live on a client, apart from where they are shown: the kinds and running instances
 * ({@link #applications()}), the stores, the services, the notification service, failures and the connection. A
 * {@link ApplicationHost} (the desktop) shows them and asks it.
 *
 * <pre>{@code
 * ApplicationRuntime runtime = ApplicationRuntime.of(document);       // from any document of the shell or an application
 * runtime.useStorage(gameDir);                                        // once, before anything launches
 * runtime.applications().launch(MyApp.KIND, null);
 * CgConfigStorage mine = runtime.extensionStore("mymod:planner");
 * runtime.notifications().show(Notification.info("Saved"));
 * }</pre>
 *
 * <p>On a dedicated server, {@link #server()}: it lists every kind and runs none.</p>
 *
 * <ul>
 *   <li>Its registry, stores and services are touched on the host's thread; {@link #reportFailure} and
 *       {@link #notifications()} from any.</li>
 *   <li>{@link #of} answers null for a document no runtime was given: a document is given one when its host attaches
 *       it ({@link #attach}).</li>
 *   <li>Storage is said once ({@link #useStorage}); with none, {@code launch} refuses by name rather than writing
 *       somewhere nobody chose.</li>
 * </ul>
 */
public final class ApplicationRuntime {

    // Threads: guarded by its own monitor.
    private static final Map<UIDocument, ApplicationRuntime> BY_DOCUMENT = new WeakHashMap<>();

    @Nullable
    private static volatile ApplicationRuntime server;

    private volatile ApplicationHost host = ApplicationHost.NONE;
    private final ApplicationRegistry applications = new ApplicationRegistry(this);
    private final ConcurrentHashMap<Class<?>, Object> services = new ConcurrentHashMap<>();

    @Nullable
    private CgConfigStorage config;
    @Nullable
    private Path cacheRoot;
    @Nullable
    private Supplier<Path> localWorld;
    @Nullable
    private Supplier<WorkspaceClient> workspace;
    @Nullable
    private Supplier<CgProtocolConnection<Object>> connection;

    /** It was given somewhere to write: {@link #config()} answers it from now on. */
    public final Signal.Action onStorage = new Signal.Action();

    /** The runtime {@code document} belongs to, or null when none was attached to it. Any thread. */
    @Nullable
    public static ApplicationRuntime of(@Nullable UIDocument document) {
        if (document == null) return null;
        synchronized (BY_DOCUMENT) {
            return BY_DOCUMENT.get(document);
        }
    }

    /** The runtime of the document whose thread this is, or null. */
    @Nullable
    public static ApplicationRuntime current() {
        return of(UIDocument.current());
    }

    /**
     * The client's runtime, from any thread: the one its screen installs, with its shell built at the first ask whether
     * or not the desktop was ever opened. Null with no client screen installed (a server, a test that installs none).
     */
    @Nullable
    public static ApplicationRuntime client() {
        return client.get();
    }

    /** Installs what {@link #client()} answers: the client's screen, at its install. */
    public static void useClient(Supplier<ApplicationRuntime> made) {
        client = made;
    }

    // Threads: written at a client screen's install and dispose, read from any thread.
    private static volatile Supplier<ApplicationRuntime> client = () -> null;

    /** A dedicated server's: every kind listed, nothing shown or run. Made at the first call. */
    public static ApplicationRuntime server() {
        ApplicationRuntime made = server;
        if (made != null) return made;
        synchronized (ApplicationRuntime.class) {
            if (server == null) server = new ApplicationRuntime();
            return server;
        }
    }

    /** Makes {@code document} one of this runtime's: {@link #of} answers this for it. Weakly held. */
    public void attach(UIDocument document) {
        synchronized (BY_DOCUMENT) {
            BY_DOCUMENT.put(document, this);
        }
    }

    /** Shows this runtime's applications through {@code shown}. */
    public void useHost(ApplicationHost shown) {
        this.host = shown == null ? ApplicationHost.NONE : shown;
    }

    /** What shows this runtime's applications; {@link ApplicationHost#NONE} until one is installed. */
    public ApplicationHost host() {
        return host;
    }

    /** What is installed and what is running. */
    private volatile LongSupplier clock = System::nanoTime;

    /** Now, in nanoseconds: what an instance's idle time is measured on. */
    public long nanos() {
        return clock.getAsLong();
    }

    /** Measures time on {@code nanos} instead of the system's: a test's fake clock. */
    public void useClock(LongSupplier nanos) {
        this.clock = nanos;
    }

    /** How long a screen may stay hidden before it opens at its start, from the player's setting; 0 for never. */
    public long idleResetNanos() {
        int minutes = UserSettings.current().idleResetMinutes();
        return minutes <= 0 ? 0L : minutes * 60_000_000_000L;
    }

    public ApplicationRegistry applications() {
        return applications;
    }

    // ── Stores ──────────────────────────────────────────────────────────────────────────────────────────────────

    /**
     * Where this runtime keeps everything, under the game's directory: its config store and its cache root. Once,
     * before anything launches; there is no default.
     *
     * <pre>{@code
     * runtime.useStorage(gameDir);
     * runtime.applications().launch(kind, workspace);
     * }</pre>
     */
    public ApplicationRuntime useStorage(Path installation) {
        CgConfigStorage storage = new CgLocalConfigStorage(CrystalGuiStorage.configIn(installation));
        UserSettingsStore.attach(storage);
        // A PATH, NOT A STORAGE: CgLocalConfigStorage creates its directory eagerly, and a cache/ that exists before
        // anything derived does is a directory nobody can explain.
        this.cacheRoot = CrystalGuiStorage.LAYOUT.cacheIn(installation);
        return useConfig(storage);
    }

    /** {@code storage} as this runtime's store, with no cache: what a host that names its own store says. */
    public ApplicationRuntime useConfig(CgConfigStorage storage) {
        this.config = storage;
        onStorage.emit();
        // AUTOSTART AS SOON AS THERE IS SOMEWHERE TO READ SETTINGS FROM: a hook that records from the first frame is
        // only worth anything before the first frame.
        applications.autostart();
        return this;
    }

    /** This runtime's private records, or null when it was never given anywhere. */
    @Nullable
    public CgConfigStorage config() {
        return config;
    }

    /** Where derived output goes, disposable in its entirety; null when there is nowhere to write. */
    @Nullable
    public Path cacheRoot() {
        return cacheRoot;
    }

    /** Tells this runtime how to find the world it is itself serving. @see #workspaceStore */
    public ApplicationRuntime useLocalWorld(@Nullable Supplier<Path> worldDirectory) {
        this.localWorld = worldDirectory;
        return this;
    }

    /**
     * Where one workspace's own state goes: its session, backups and local history. Beside the world when this
     * process serves it; otherwise in this installation's tree, keyed by the identity the server greeted with.
     */
    public CgConfigStorage workspaceStore(String identity) {
        Path world = localWorld == null ? null : localWorld.get();
        CgConfigStorage root = world == null ? config : new CgLocalConfigStorage(CrystalGuiStorage.configIn(world));
        if (root == null) throw new IllegalStateException("the runtime has nowhere to write; call useStorage first");
        return root.scoped(CrystalGuiStorage.PROJECTS).scoped(identity);
    }

    /**
     * Where one workbench extension keeps what a user made with it, the same in every application and workspace on this
     * installation; null when this runtime was given nowhere to write.
     *
     * <pre>{@code
     * CgConfigStorage library = runtime.extensionStore("crystalgui:uibuilder");   // …/extensions/crystalgui.uibuilder
     * }</pre>
     */
    @Nullable
    public CgConfigStorage extensionStore(String extensionId) {
        return config == null ? null : config.scoped(CrystalGuiStorage.EXTENSIONS).scoped(extensionId);
    }

    // ── Services, notices, failures, the connection ─────────────────────────────────────────────────────────────

    /**
     * A service this runtime keeps for its applications, made on first use: state that belongs to the runtime and not
     * to the process, so two runtimes never share it.
     *
     * <pre>{@code
     * ProfilerSettings settings = runtime.service(ProfilerSettings.class, ProfilerSettings::new);
     * }</pre>
     */
    public <T> T service(Class<T> type, Supplier<? extends T> create) {
        return type.cast(services.computeIfAbsent(type, key -> create.get()));
    }

    /** The service of {@code type} made so far, or null. */
    @Nullable
    public <T> T service(Class<T> type) {
        return type.cast(services.get(type));
    }

    /** What anything in this runtime says happened, and where it is kept. Any thread. */
    public NotificationService notifications() {
        return service(NotificationService.class, NotificationService::new);
    }

    /**
     * Reports a failure someone should hear of: the box of {@code applicationId}'s, one an application, or a box of its
     * own for none. Any thread.
     *
     * <pre>{@code
     * runtime.reportFailure("mymod:editor", "My Editor", "My Editor could not be opened.", failed);
     * }</pre>
     */
    public void reportFailure(@Nullable String applicationId, String title, String message, @Nullable Throwable cause) {
        ApplicationKind kind = applicationId == null ? null : applications.byId(applicationId);
        host.reportFailure(kind, title, message, cause);
    }

    /**
     * Tells this runtime how to find the workspace its host is connected to, which a launch runs against. Asked at each
     * launch, since a host rebinds it on reconnect.
     */
    public ApplicationRuntime useWorkspace(@Nullable Supplier<WorkspaceClient> connected) {
        this.workspace = connected;
        return this;
    }

    /** The host's workspace, or null with no connection, as on a title screen. */
    @Nullable
    public WorkspaceClient workspace() {
        return workspace == null ? null : workspace.get();
    }

    /** Tells this runtime which connection its host is on. Asked at each use, since a host rebinds it on reconnect. */
    /**
     * Where work that touches networked objects runs: the client thread, unless named. A test rig, whose clients run
     * on its own thread, names that.
     */
    public ApplicationRuntime useClientThread(Executor thread) {
        this.clientThread = Objects.requireNonNull(thread, "thread");
        return this;
    }

    /** @see #useClientThread */
    public Executor clientThread() {
        return clientThread;
    }

    private volatile Executor clientThread = CgHostThread.CLIENT::run;

    public ApplicationRuntime useConnection(@Nullable Supplier<CgProtocolConnection<Object>> connected) {
        this.connection = connected;
        return this;
    }

    /** The host's connection to its server, or null when there is none. */
    @Nullable
    public CgProtocolConnection<Object> connection() {
        return connection == null ? null : connection.get();
    }

    private volatile Commands commands = Commands.process();

    /**
     * Where its installed kinds' server commands are listed: the process list, so every surface's palette has them,
     * unless named. A test rig with several clients in one process names one each.
     */
    public ApplicationRuntime useCommands(Commands commands) {
        this.commands = Objects.requireNonNull(commands, "commands");
        return this;
    }

    /** @see #useCommands */
    public Commands commands() {
        return commands;
    }
}
