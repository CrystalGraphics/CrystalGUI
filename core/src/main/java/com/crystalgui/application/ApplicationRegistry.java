package com.crystalgui.application;

import com.crystalgui.core.command.Commands;
import com.crystalgui.core.command.Command;
import com.crystalgui.CrystalGuiPlugin;
import com.crystalgui.CrystalGuiPlugins;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import com.crystalgraphics.storage.config.CgConfigStorage;
import com.crystalgraphics.trace.CgTrace;
import com.crystalgraphics.job.reply.CgPendingReply;
import com.crystalgraphics.job.reply.CgReply;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.dispose.Disposable;
import com.crystalgui.core.notify.Notification;
import com.crystalgui.application.session.ClientSessions;
import com.crystalgraphics.net.CgPermission;
import com.crystalgraphics.net.protocol.CgProtocolConnection;
import com.crystalgui.core.settings.Setting;
import com.crystalgui.core.settings.SettingsCategory;
import com.crystalgui.core.settings.SettingsRegistry;
import com.crystalgui.core.signal.Signal;
import com.crystalgui.core.storage.CrystalGuiStorage;
import com.crystalgui.core.trace.UiTrace;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.application.state.StateKey;
import com.crystalgui.core.property.Property;

/**
 * What is <b>installed</b> in a runtime, and what is <b>running</b>: every question about products rather than about
 * windows. Reached with {@code runtime.applications()}.
 *
 * <pre>{@code
 * ApplicationRegistry apps = runtime.applications();
 * apps.install(Planner.KIND);                          // or listed by a CrystalGuiPlugin
 * Application planner = apps.launch(Planner.KIND, workspace);
 * ApplicationKind opener = apps.handlerFor(resource);  // which product opens this file
 * apps.onDidChange.connect(launcher::refresh);
 * }</pre>
 *
 * <ul>
 *   <li>Every application a {@link CrystalGuiPlugin} lists is installed at the first question, so what a runtime
 *       offers is a function of the jars present.</li>
 *   <li>{@link #launch} scopes the storage it is given by the kind's id, so two applications keep separate sessions and
 *       settings.</li>
 *   <li>The host's thread: every method but {@link #forget}, and what an {@link AppContext} asks about itself, which
 *       an application calls from its own.</li>
 * </ul>
 */
public final class ApplicationRegistry {

    /** A third fault of one kind within this long is a crash loop: its box says it keeps stopping. */
    public static final long LOOP_NANOS = 60_000_000_000L;
    public static final int LOOP_FAULTS = 3;

    private final ApplicationRuntime runtime;
    private final List<ApplicationKind> installed = new ArrayList<>();
    private final List<Application> running = new ArrayList<>();
    /** What {@link #installRun} installed, by id: each withdraws it. */
    private final Map<String, Disposable> ran = new HashMap<>();
    /** The kind each running instance was launched from. */
    private final Map<Application, ApplicationKind> kinds = new ConcurrentHashMap<>();
    /** Each running application's own client on the workspace, released when it quits. */
    private final Map<Application, WorkspaceClient> clients = new IdentityHashMap<>();
    /** The documents applications run in, until they quit. */
    private final Map<Application, ApplicationDocument> documentsOf = new IdentityHashMap<>();
    // Concurrent: a build writes `contexts` on the application's thread, and an AppContext reads these from there
    /** The document each launch's context builds in, so the host can find it before the application exists. */
    private final Map<AppContext, ApplicationDocument> contexts = new ConcurrentHashMap<>();
    /** The instance each context was handed to. */
    private final Map<AppContext, Application> instances = new ConcurrentHashMap<>();
    /** When each kind last faulted, newest last: three within {@link #LOOP_NANOS} is a crash loop. */
    private final Map<String, ArrayDeque<Long>> recentFaults = new HashMap<>();
    /** Kinds already told they need a server, so a host retrying every frame says so once. */
    private final Set<String> refusedForNoServer = new HashSet<>();

    /** Something was installed, launched or quit: what a launcher and a taskbar redraw from. */
    public final Signal.Action onDidChange = new Signal.Action();

    /** An application gave state to keep for the next session: a host that records the session writes it soon. */
    public final Signal.Action onSessionChanged = new Signal.Action();

    private boolean bootstrapped;
    private boolean autostarted;
    @Nullable
    private ApplicationKind primary;

    ApplicationRegistry(ApplicationRuntime runtime) {
        this.runtime = runtime;
    }

    /**
     * Installs every application the plug-ins list, once. Called at the top of every read, so a launcher drawing a
     * list, an "open with" lookup and a launch all find the same set.
     */
    public void bootstrap() {
        if (bootstrapped) return;
        // SET BEFORE THE LOOP: a service installs, and install bootstraps.
        bootstrapped = true;
        ApplicationKind first = CrystalGuiPlugins.primary();
        for (ApplicationKind kind : CrystalGuiPlugins.applications()) {
            if (kind == first) installPrimary(kind);
            else install(kind);
        }
    }

    /**
     * Makes an application available. Install what you offer as the runtime appears, never on first open: a pin saved
     * by an earlier run shows only once its application is.
     *
     * <pre>{@code
     * runtime.applications().install(picker.kind());
     * }</pre>
     *
     * @return a handle that withdraws it; running instances are left alone
     */
    public Disposable install(ApplicationKind kind) {
        if (kind == null) return () -> { };
        bootstrap();
        for (ApplicationKind already : installed) {
            if (already.id().equals(kind.id())) {
                // Two manifests under one id is a packaging mistake; silently it is one entry opening another's product.
                CrystalGuiCore.LOGGER.warn("[cgui] an application is already installed under '{}'; "
                        + "the second manifest is ignored", kind.id());
                return () -> { };
            }
        }
        installed.add(kind);
        declareSettings(kind);
        declareCommands(kind);
        List<Disposable> servers = declareServerCommands(kind);
        if (autostarted) runAutostart(kind);
        onDidChange.emit();
        return () -> {
            for (Disposable d : servers) d.dispose();
            if (installed.remove(kind)) onDidChange.emit();
        };
    }

    /**
     * Installs {@code kind} in place of the one {@link ApplicationKind#run} listed under its id before, quitting what
     * runs of that. The host's thread.
     */
    void installRun(ApplicationKind kind) {
        if (isInstalled(kind)) return;
        Disposable before = ran.remove(kind.id());
        if (before != null) {
            for (Application old : running(kind)) quit(old);
            before.dispose();
        } else if (byId(kind.id()) != null) {
            throw new IllegalStateException("'" + kind.id() + "' is another application's id here: run yours under its own");
        }
        ran.put(kind.id(), install(kind));
    }

    /**
     * Its server's commands, in this runtime's list: each enabled by its permission as the server last answered it, and
     * run by asking the server, whose refusal is shown.
     */
    private List<Disposable> declareServerCommands(ApplicationKind kind) {
        List<Disposable> out = new ArrayList<>();
        for (ApplicationKind.ServerCommand declared : kind.serverCommands()) {
            Command command = Command.of(declared.id(), ApplicationKind.text(declared.label()))
                    .enabledWhen(ctx -> declared.permission() == null || CgPermission.granted(declared.permission()))
                    .run(() -> runtime.clientThread().execute(() -> {
                        CgProtocolConnection<Object> connection = ClientSessions.connectionOf(runtime);
                        if (connection == null) return;
                        ClientSessions.of(connection).run(kind, declared.id()).onError(error -> runtime.notifications()
                                .show(Notification.warning(ApplicationKind.text(declared.label()) + ": " + error.code())
                                        .from(kind.id(), kind.displayName())));
                    }));
            if (declared.key() != null) command.binding(declared.key());
            out.add(runtime.commands().register(command));
        }
        return out;
    }

    /**
     * Its commands, in the process list: each runs on the application in scope, so a key, a menu row and a button all
     * reach the instance they are pressed in.
     */
    private static void declareCommands(ApplicationKind kind) {
        for (ApplicationKind.KindCommand declared : kind.commands()) {
            Command command = Command.of(declared.id(), ApplicationKind.text(declared.label()))
                    .enabledWhereData(data -> {
                        AppContext app = data.get(AppContext.DATA_KEY);
                        return app != null && app.kind() == kind
                                && (declared.enabled() == null || declared.enabled().test(app));
                    })
                    .runWithData(data -> {
                        AppContext app = data.get(AppContext.DATA_KEY);
                        if (app != null && app.kind() == kind) declared.run().accept(app);
                    });
            if (declared.key() != null) command.binding(declared.key());
            Commands.process().register(command);
        }
    }

    /** Its settings on a page of their own under its title; a declaration is global, so a second runtime repeats it. */
    private static void declareSettings(ApplicationKind kind) {
        if (kind.settings().isEmpty()) return;
        SettingsCategory.page(kind.settingsPath(), kind.displayName());
        for (Setting<?> setting : kind.settings()) SettingsRegistry.get().register(setting);
    }

    /**
     * Installs {@code kind} as the primary application: what a host's "open the application" key launches, and what
     * fills an empty desktop. The first claim wins; a second is logged and installed as an ordinary application.
     *
     * <pre>{@code
     * public void register(Registrar add) {               // in your CrystalGuiPlugin
     *     add.primaryApplication(MyEditor.KIND);
     * }
     * }</pre>
     */
    public Disposable installPrimary(ApplicationKind kind) {
        Disposable handle = install(kind);
        if (primary != null) {
            CrystalGuiCore.LOGGER.warn("[cgui] '{}' asked to be the primary application, which '{}' already is",
                    kind.id(), primary.id());
            return handle;
        }
        primary = kind;
        return () -> {
            if (primary == kind) primary = null;
            handle.dispose();
        };
    }

    /** What {@link #installPrimary} declared, or null. */
    @Nullable
    public ApplicationKind primary() {
        bootstrap();
        return primary;
    }

    /**
     * Runs every installed application's {@link ApplicationKind#autostart} hook, once, when the runtime first has
     * storage; a kind installed afterwards runs its hook on install. A hook that throws costs its own application.
     */
    public void autostart() {
        if (autostarted || runtime.config() == null) return;
        autostarted = true;
        bootstrap();
        for (ApplicationKind kind : List.copyOf(installed)) runAutostart(kind);
    }

    private void runAutostart(ApplicationKind kind) {
        Consumer<AppContext> hook = kind.autostartHook();
        CgConfigStorage storage = runtime.config();
        if (hook == null || storage == null) return;
        try {
            hook.accept(new AppContext(kind, runtime, scoped(kind, storage), cacheFor(kind, runtime.cacheRoot()), null));
        } catch (RuntimeException | LinkageError failed) {
            CrystalGuiCore.LOGGER.error("[cgui] the autostart of '{}' failed: {}", kind.id(), failed.getMessage(), failed);
            // A NOTICE, NOT A BOX: nobody asked for this application, so nothing is waiting on it.
            FaultReport report = FaultReport.of(FaultReport.Kind.COULDNT_START, kind.displayName(), failed);
            runtime.notifications().show(Notification.error(report.title()).from(kind.id(), kind.displayName())
                    .withDetail(report.reason()));
        }
    }

    /** Ids of a server's kinds offered to this player alone ({@code ApplicationKind.offerTo}). */
    private final Set<String> offeredHere = ConcurrentHashMap.newKeySet();

    private final Set<String> unlisted = ConcurrentHashMap.newKeySet();

    /**
     * What the launcher lists: everything installed but a server's kind that was not offered, to every player or to
     * this one, and what was {@link #unlist unlisted}.
     */
    public List<ApplicationKind> listed() {
        List<ApplicationKind> out = new ArrayList<>();
        for (ApplicationKind kind : installed()) {
            if (unlisted.contains(kind.id())) continue;
            if (kind.fromServer() == null || kind.offered() || offeredHere.contains(kind.id())) out.add(kind);
        }
        return out;
    }

    /** Lists the server's kind {@code id} in the launcher for this player, installed now or later. */
    public void list(String id) {
        offeredHere.add(id);
        unlisted.remove(id);
        onDidChange.emit();
    }

    /** Keeps {@code id} out of the launcher, until {@link #list}. It stays installed, and opens as before from anywhere else. */
    public void unlist(String id) {
        if (unlisted.add(id)) onDidChange.emit();
    }

    /** Everything installed, in installation order. */
    public List<ApplicationKind> installed() {
        bootstrap();
        return List.copyOf(installed);
    }

    @Nullable
    public ApplicationKind byId(String id) {
        bootstrap();
        for (ApplicationKind kind : installed) {
            if (kind.id().equals(id)) return kind;
        }
        return null;
    }

    /**
     * Launches onto the runtime's own storage: the usual call. Refuses by name when nobody said where the runtime
     * writes, rather than inventing somewhere.
     *
     * @return the instance, or null when it could not be started
     */
    @Nullable
    public Application launch(ApplicationKind kind, @Nullable WorkspaceClient workspace) {
        return launch(kind, workspace, List.of());
    }

    /** As {@link #launch(ApplicationKind, WorkspaceClient)}, handing {@code open} to the instance once it is built. */
    @Nullable
    public Application launch(ApplicationKind kind, @Nullable WorkspaceClient workspace, List<Resource> open) {
        requireListed(kind);
        CgConfigStorage storage = runtime.config();
        if (storage == null) {
            CrystalGuiCore.LOGGER.warn("[cgui] '{}' was not launched: the runtime has nowhere to write. "
                    + "Call useStorage(installation) first.", kind.id());
            return null;
        }
        return launch(kind, workspace, storage, runtime.cacheRoot(), open);
    }

    /** Launches onto {@code storage}, with nowhere to cache derived output. */
    @Nullable
    public Application launch(ApplicationKind kind, @Nullable WorkspaceClient workspace, CgConfigStorage storage) {
        return launch(kind, workspace, storage, null, List.of());
    }

    /** Launches onto {@code storage} and {@code cacheRoot} ({@code crystalgui/cache}, or null for none). */
    @Nullable
    public Application launch(ApplicationKind kind, @Nullable WorkspaceClient workspace, CgConfigStorage storage,
                              @Nullable Path cacheRoot) {
        return launch(kind, workspace, storage, cacheRoot, List.of());
    }

    /**
     * Starts one, or brings forward the instance a single-instance kind has, handing it
     * {@code open}. Refuses, with a named reason, when the kind cannot run here: no factory, or no workspace where its
     * manifest needs one.
     */
    @Nullable
    public Application launch(ApplicationKind kind, @Nullable WorkspaceClient workspace, CgConfigStorage storage,
                              @Nullable Path cacheRoot, List<Resource> open) {
        return start(kind, workspace, storage, cacheRoot, open, null, null, false, false);
    }

    /**
     * Launches {@code kind} as {@link #launch(ApplicationKind, WorkspaceClient)} does, its build on its own thread while
     * this one goes on: answered on the host's thread once built, with null when it was refused or failed. What a
     * launch gesture does behind the host's loading view.
     *
     * <pre>{@code
     * applications.launchLater(kind, workspace).then(app -> { if (app != null) host.activate(app); });
     * }</pre>
     *
     * <ul>
     *   <li>A refusal (no factory, no server it needs, nowhere to write) answers at once.</li>
     *   <li>A single instance already running is the answer, at once.</li>
     * </ul>
     */
    public CgReply<Application> launchLater(ApplicationKind kind, @Nullable WorkspaceClient workspace) {
        return launchLater(kind, workspace, List.of());
    }

    /** As {@link #launchLater(ApplicationKind, WorkspaceClient)}, handing {@code open} to the instance. */
    public CgReply<Application> launchLater(ApplicationKind kind, @Nullable WorkspaceClient workspace,
                                            List<Resource> open) {
        requireListed(kind);
        CgPendingReply<Application> answer = new CgPendingReply<>(null);
        CgConfigStorage storage = runtime.config();
        if (storage == null) {
            CrystalGuiCore.LOGGER.warn("[cgui] '{}' was not launched: the runtime has nowhere to write. "
                    + "Call useStorage(installation) first.", kind.id());
            answer.resolve(null);
            return answer;
        }
        int sent = buildsSent;
        Application now = start(kind, workspace, storage, runtime.cacheRoot(), open, null, answer, false, false);
        // answered here unless its build went out
        if (buildsSent == sent) answer.resolve(now);
        return answer;
    }

    /**
     * Opens {@code kind} as {@code as}: a single instance already running moves there, keeping its state; otherwise one
     * starts there. What {@code KIND.open().as(..).show()} does.
     *
     * <pre>{@code
     * runtime.applications().open(Trader.KIND, runtime.workspace(), Presentation.SCREEN);
     * }</pre>
     */
    @Nullable
    public Application open(ApplicationKind kind, @Nullable WorkspaceClient workspace, Presentation as) {
        requireListed(kind);
        CgConfigStorage storage = runtime.config();
        if (storage == null) {
            CrystalGuiCore.LOGGER.warn("[cgui] '{}' was not opened: the runtime has nowhere to write. "
                    + "Call useStorage(installation) first.", kind.id());
            return null;
        }
        return start(kind, workspace, storage, runtime.cacheRoot(), List.of(), as, null, false, false);
    }

    /**
     * Builds {@code kind} on this client without asking its server: the client's half of a session the server opened,
     * or a preview with no server (its states then given by hand, {@code Replica.fixture}). Every other launch of a kind
     * holding state asks the server, which opens it through the kind's {@code onAsk}.
     *
     * <pre>{@code
     * Application app = applications.openHere(Bank.KIND, null, Presentation.WINDOW);
     * applications.contextOf(app).state(Bank.ACCOUNT).fixture(Map.of("gold", 40));
     * }</pre>
     */
    @Nullable
    public Application openHere(ApplicationKind kind, @Nullable WorkspaceClient workspace, Presentation as) {
        requireListed(kind);
        CgConfigStorage storage = runtime.config();
        if (storage == null) {
            CrystalGuiCore.LOGGER.warn("[cgui] '{}' was not opened: the runtime has nowhere to write. "
                    + "Call useStorage(installation) first.", kind.id());
            return null;
        }
        return start(kind, workspace, storage, runtime.cacheRoot(), List.of(), as, null, true, false);
    }

    /**
     * Opens one more of {@code kind} in a window, beside any already running, even where the kind allows only one: for a
     * tool that shows an application several times at once, as the documentation's picture studio does. A kind holding
     * state is asked of its server as any launch is.
     *
     * <pre>{@code
     * Application second = applications.openAnother(Quest.KIND, runtime.workspace());
     * }</pre>
     */
    @Nullable
    public Application openAnother(ApplicationKind kind, @Nullable WorkspaceClient workspace) {
        requireListed(kind);
        CgConfigStorage storage = runtime.config();
        if (storage == null) {
            CrystalGuiCore.LOGGER.warn("[cgui] '{}' was not opened: the runtime has nowhere to write. "
                    + "Call useStorage(installation) first.", kind.id());
            return null;
        }
        return start(kind, workspace, storage, runtime.cacheRoot(), List.of(), Presentation.WINDOW, null, false, true);
    }

    /** The running instance a launch with {@code open} belongs to, or null where it gets its own. */
    @Nullable
    public Application instanceFor(ApplicationKind kind, List<Resource> open) {
        if (kind.isWindowPerResource() && !open.isEmpty()) {
            for (Application live : running(kind)) {
                if (live.claims(open.get(0))) return live;
            }
            return null;
        }
        return kind.isSingleInstance() ? firstRunning(kind) : null;
    }

    private int buildsSent;

    /**
     * Every launch: refused or brought forward here, asked of the server, or built on its document and finished here.
     * {@code later} builds without waiting; {@code here} builds a kind holding state without asking.
     */
    @Nullable
    private Application start(ApplicationKind kind, @Nullable WorkspaceClient workspace, CgConfigStorage storage,
                              @Nullable Path cacheRoot, List<Resource> open, @Nullable Presentation as,
                              @Nullable CgPendingReply<Application> later, boolean here, boolean another) {
        requireListed(kind);
        if (!another) {
            Application already = instanceFor(kind, open);
            if (already != null) {
                if (as != null) runtime.host().present(already, as);
                else runtime.host().activate(already);
                // AND THE ARGUMENT STILL LANDS, in the instance already running, as a second open does on macOS.
                for (Resource resource : open) already.open(resource);
                return already;
            }
        }
        // ITS STATE IS THE SERVER'S, however it was launched (a launcher, a pin, a key, a restored session): built here
        // only once the server opens it, or it waits on a state that never comes
        if (!here && !kind.states().isEmpty()) return ask(kind, as, later);
        if (kind.requiresConnection() && workspace == null) {
            if (refusedForNoServer.add(kind.id())) {
                CrystalGuiCore.LOGGER.warn("[cgui] '{}' needs a server and there is none; it was not launched.",
                        kind.id());
            }
            return null;
        }
        if (kind.factory() == null) {
            CrystalGuiCore.LOGGER.warn("[cgui] the application '{}' declares no launch factory", kind.id());
            return null;
        }
        ApplicationDocument document = runtime.host().openDocument(kind);
        String clientName = kind.displayName();
        WorkspaceClient[] madeClient = {null};
        AppContext[] madeContext = {null};
        // THE CLIENT AND THE APPLICATION IN ONE HOP to the document's thread: a client answers where it was made.
        Supplier<Application> build = () -> {
            WorkspaceClient client = workspace == null ? null : workspace.service().client(clientName);
            madeClient[0] = client;
            AppContext made = new AppContext(kind, runtime, scoped(kind, storage), cacheFor(kind, cacheRoot), client);
            madeContext[0] = made;
            made.launchedWith(open);
            if (document != null) {
                contexts.put(made, document);
                made.sequence(document.document()::execute);
                // ITS SCOPE, the whole of its own document: any element in it reaches it through AppContext.of.
                document.document().addDataProvider(key -> key == AppContext.DATA_KEY ? made : null);
            }
            return kind.factory().apply(made);
        };
        long launching = CgTrace.stamp(UiTrace.FLOW);
        if (later != null) {
            buildsSent++;
            // ON ITS OWN THREAD; with no document of its own, on the host's next turn: never in the asking call
            Executor buildOn = document != null ? document::execute : runtime.host()::post;
            buildOn.execute(() -> {
                Application built;
                Throwable failure = null;
                try {
                    built = build.get();
                } catch (RuntimeException | LinkageError failed) {
                    built = null;
                    failure = failed;
                }
                Application application = built;
                Throwable cause = failure;
                runtime.host().execute(() -> {
                    later.resolve(cause != null ? failed(kind, as, cause, madeContext[0], madeClient[0], document)
                            : finish(kind, application, document, madeContext[0], madeClient[0], open, as, launching));
                });
            });
            return null;
        }
        Application application;
        try {
            application = document == null ? build.get() : document.ask(build);
        } catch (RuntimeException | LinkageError failed) {
            return failed(kind, as, failed, madeContext[0], madeClient[0], document);
        }
        return finish(kind, application, document, madeContext[0], madeClient[0], open, as, launching);
    }

    /**
     * Asks the server to open {@code kind}, a kind holding state: {@code later} answered with the application once the
     * server has opened it, or null when it refused or there is no server to ask. Answers null now either way.
     */
    @Nullable
    private Application ask(ApplicationKind kind, @Nullable Presentation as, @Nullable CgPendingReply<Application> later) {
        CgProtocolConnection<Object> connection = ClientSessions.connectionOf(runtime);
        if (connection == null) {
            if (refusedForNoServer.add(kind.id())) {
                CrystalGuiCore.LOGGER.warn("[cgui] '{}' shows the server's state and there is no server to ask; it was not "
                        + "opened.", kind.id());
            }
            return null;
        }
        Presentation where = as != null ? as : kind.presents();
        if (later != null) buildsSent++;
        runtime.clientThread().execute(() -> ClientSessions.of(connection).ask(kind, "", where)
                .then(app -> {
                    if (later != null) later.resolve(app);
                })
                .onError(error -> {
                    CrystalGuiCore.LOGGER.info("[cgui] the server did not open '{}': {}", kind.id(), error);
                    if (later != null) later.resolve(null);
                }));
        return null;
    }

    /** Its host shows its loading view while a state its kind holds has not arrived: read on its own thread. */
    private void watchStates(Application application, AppContext context, @Nullable ApplicationDocument document) {
        List<StateKey<?>> keys = context.kind().states();
        if (keys.isEmpty()) return;
        Runnable watch = () -> {
            List<Property<Boolean>> present = new ArrayList<>(keys.size());
            for (StateKey<?> key : keys) present.add(context.state(key).present());
            boolean[] shown = {false};
            Runnable check = () -> {
                boolean missing = false;
                for (Property<Boolean> p : present) missing |= !p.get();
                if (missing == shown[0]) return;
                boolean now = shown[0] = missing;
                runtime.host().execute(() -> runtime.host().loading(application, now));
            };
            for (Property<Boolean> p : present) p.changed.connect((was, is) -> check.run());
            check.run();
        };
        if (document == null) watch.run();
        else document.execute(watch);
    }

    /** An application that threw costs its own launch and nothing else. */
    @Nullable
    private Application failed(ApplicationKind kind, @Nullable Presentation as, Throwable failed, @Nullable AppContext context,
                               @Nullable WorkspaceClient client, @Nullable ApplicationDocument document) {
        CrystalGuiCore.LOGGER.error("[cgui] the application '{}' failed to launch: {}", kind.id(), failed.getMessage(), failed);
        couldntStart(kind, as, failed);
        ended(context, client, document);
        return null;
    }

    /** A built application, on the host's thread: recorded, restored from its snapshot, shown. */
    @Nullable
    private Application finish(ApplicationKind kind, @Nullable Application application, @Nullable ApplicationDocument document,
                               AppContext made, @Nullable WorkspaceClient client, List<Resource> open,
                               @Nullable Presentation as, long launching) {
        CgTrace.zoneDone(UiTrace.FLOW, "app:launch", launching);
        AppContext[] madeContext = {made};
        WorkspaceClient[] madeClient = {client};
        if (application == null) {
            ended(madeContext[0], madeClient[0], document);
            return null;
        }
        if (madeClient[0] != null) clients.put(application, madeClient[0]);
        instances.put(madeContext[0], application);
        if (document != null) {
            documentsOf.put(application, document);
            document.name(kind.displayName());
        }
        refusedForNoServer.remove(kind.id());
        running.add(application);
        kinds.put(application, kind);
        // BUILT FROM ITS SNAPSHOT, where one was left, before its first frame.
        String snapshot = snapshots.remove(kind.id());
        if (snapshot != null && !snapshot.isEmpty()) {
            AppContext context = madeContext[0];
            onApplication(application, () -> {
                try {
                    InstanceSnapshot.read(application, context, snapshot);
                } catch (RuntimeException unreadable) {
                    CrystalGuiCore.LOGGER.warn("[cgui] '{}' opened fresh: its snapshot did not read", kind.id(), unreadable);
                }
            });
        }
        runtime.host().launched(application, document, as, () -> quit(application));
        watchStates(application, made, document);
        if (!open.isEmpty()) {
            Runnable hand = () -> {
                for (Resource resource : open) application.open(resource);
            };
            if (document == null) hand.run();
            else document.execute(hand);
        }
        onDidChange.emit();
        return application;
    }

    private void ended(@Nullable AppContext context, @Nullable WorkspaceClient client,
                       @Nullable ApplicationDocument document) {
        if (context != null) contexts.remove(context);
        if (client != null) client.dispose();
        if (document != null) document.close();
    }

    /** The launch of {@code kind} threw: the host says so, as "keeps stopping" on a third within a minute. */
    void couldntStart(ApplicationKind kind, @Nullable Presentation as, Throwable cause) {
        FaultReport report = FaultReport.of(FaultReport.Kind.COULDNT_START, kind.displayName(), cause);
        boolean loop = recordFault(kind.id(), System.nanoTime()) >= LOOP_FAULTS;
        runtime.host().couldntStart(kind, as, loop ? report.as(FaultReport.Kind.KEEPS_STOPPING) : report);
    }

    /** Launches the kind that opens {@code resource}, handing it over; the instance running already gets it if one does. */
    @Nullable
    public Application open(Resource resource, @Nullable WorkspaceClient workspace, CgConfigStorage storage) {
        return open(resource, workspace, storage, null);
    }

    /** As {@link #open(Resource, WorkspaceClient, CgConfigStorage)}, with somewhere to cache. */
    @Nullable
    public Application open(Resource resource, @Nullable WorkspaceClient workspace, CgConfigStorage storage,
                            @Nullable Path cacheRoot) {
        ApplicationKind kind = handlerFor(resource);
        if (kind == null) return null;
        return launch(kind, workspace, storage, cacheRoot, List.of(resource));
    }

    /**
     * Which application opens {@code resource}, from the manifests alone. A running instance is preferred to one only
     * installed, so "open with" lands in the window somebody already has open.
     */
    @Nullable
    public ApplicationKind handlerFor(Resource resource) {
        bootstrap();
        for (Application live : running) {
            if (kindOf(live).handles(resource)) return kindOf(live);
        }
        for (ApplicationKind kind : installed) {
            if (kind.handles(resource)) return kind;
        }
        return null;
    }

    /**
     * {@code resources} dragged out of {@code source}'s application: opened in a window of that application, its single
     * instance or a new one.
     */
    public void openDropped(Application source, List<Resource> resources) {
        CgConfigStorage storage = runtime.config();
        if (storage == null) return;
        ApplicationKind kind = kindOf(source);
        launch(kind, clients.get(source), storage, runtime.cacheRoot(), resources);
    }

    /**
     * Disposes {@code application} where it was built and waits: for a host going down. One whose document does not
     * answer is asked without waiting, so it cannot hold the host.
     */
    public void dispose(Application application) {
        ApplicationDocument document = documentsOf.get(application);
        if (document == null) application.dispose();
        else if (document.answers()) document.run(application::dispose);
        else document.execute(application::dispose);
    }

    /** Quits {@code application} once its main window is gone: its own {@code dispose()}, then off the list. */
    void quit(Application application) {
        if (!running.contains(application)) return;
        ApplicationDocument document = documentsOf.get(application);
        // ITS DISPOSE RUNS WHERE IT WAS BUILT, ahead of the document's end.
        if (document == null) application.dispose();
        else document.execute(application::dispose);
        forget(application);
    }

    /** Tells {@code application} the user closed its window on its own. @see Application#dismissed */
    public void dismiss(Application application) {
        ApplicationDocument document = documentsOf.get(application);
        if (document == null) application.dismissed();
        else document.execute(application::dismissed);
    }

    /** Tells {@code application} the user closed its window along with its others. @see Application#dismissedWithOthers */
    public void dismissWithOthers(Application application) {
        ApplicationDocument document = documentsOf.get(application);
        if (document == null) application.dismissedWithOthers();
        else document.execute(application::dismissedWithOthers);
    }

    // ── The life of an instance ─────────────────────────────────────────────────────────────────────────────────

    /** Where an instance is in its life, the same in every host. */
    public enum Life {
        /** Drawn; its document framed. */
        SHOWN,
        /** Put away and kept: no frame, no layout, its document not framed; {@code hidden()} told. */
        HIDDEN,
        /** Disposed; the next open is a new instance. */
        DESTROYED
    }

    private static final class Lived {
        Life state = Life.SHOWN;
        long hiddenAt;
        @Nullable
        Presentation hiddenAs;
    }

    private final Map<Application, Lived> lives = new IdentityHashMap<>();

    /** Where {@code application} is in its life. The host's thread. */
    public Life lifeOf(Application application) {
        Lived life = lives.get(application);
        return life != null ? life.state : running.contains(application) ? Life.SHOWN : Life.DESTROYED;
    }

    /**
     * A host put it away, keeping it ({@code as} where it showed): it is told {@code hidden()} and its document is no
     * longer framed. Nothing when it is not shown. The host's thread.
     */
    public void hidden(Application application, Presentation as) {
        if (!running.contains(application)) return;
        Lived life = lives.computeIfAbsent(application, a -> new Lived());
        if (life.state != Life.SHOWN) return;
        life.state = Life.HIDDEN;
        life.hiddenAt = runtime.nanos();
        life.hiddenAs = as;
        ApplicationDocument document = documentsOf.get(application);
        onApplication(application, application::hidden);
        if (document != null) document.suspend(true);
        writeDown(application, null);
        // what lists it (a taskbar's button for a screen put away) follows
        onDidChange.emit();
    }

    /**
     * A host shows it again: its document framed, and {@code shown()} told. A screen hidden past the idle time is
     * reset first, unless its kind {@code neverTimesOut()}. Nothing when it is not hidden. The host's thread.
     */
    public void shown(Application application) {
        Lived life = lives.get(application);
        if (life == null || life.state != Life.HIDDEN) return;
        life.state = Life.SHOWN;
        long idle = runtime.idleResetNanos();
        boolean stale = life.hiddenAs == Presentation.SCREEN && idle > 0L
                && !kindOf(application).screen().neverTimesOutWhenHidden() && runtime.nanos() - life.hiddenAt > idle;
        ApplicationDocument document = documentsOf.get(application);
        if (document != null) document.suspend(false);
        AppContext context = contextOf(application);
        onApplication(application, () -> {
            if (stale) resetNow(application, context);
            application.shown();
        });
        onDidChange.emit();
    }

    /** Puts {@code application} back where a fresh instance starts. The host's thread. */
    public void reset(Application application) {
        AppContext context = contextOf(application);
        onApplication(application, () -> resetNow(application, context));
    }

    // On the application's thread
    private static void resetNow(Application application, @Nullable AppContext context) {
        if (context != null && context.kind().routes() != null) context.nav().reset();
        application.reset();
    }

    /** Runs {@code work} where {@code application} lives: its document's thread, else here. */
    private void onApplication(Application application, Runnable work) {
        ApplicationDocument document = documentsOf.get(application);
        if (document == null) work.run();
        else document.execute(work);
    }

    // ── The session ─────────────────────────────────────────────────────────────────────────────────────────────

    /** The snapshot an instance of each kind left, by kind id: evicted, or running when the last session ended. */
    private final Map<String, String> snapshots = new ConcurrentHashMap<>();
    /** The applications the last session left running, not yet relaunched. */
    private List<SessionApp> awaiting = List.of();

    /** An application a session left running, and its snapshot. */
    public record SessionApp(String id, String state) {
    }

    /** The host hands over what the last session recorded: the state each application left, and which were running. */
    public void expect(List<SessionApp> recorded) {
        awaiting = List.copyOf(recorded);
        for (SessionApp app : recorded) {
            if (!app.state().isEmpty()) snapshots.put(app.id(), app.state());
        }
    }

    /**
     * Relaunches every application the last session left running, once, each with the state it left. One that is not
     * installed, is {@linkplain ApplicationKind#isOpenedByHand() opened by hand}, is running already or refuses to
     * launch is skipped.
     *
     * <pre>{@code
     * runtime.applications().restoreSession(workspace);    // when the desktop is first shown
     * }</pre>
     */
    public void restoreSession(@Nullable WorkspaceClient workspace) {
        List<SessionApp> todo = awaiting;
        awaiting = List.of();
        for (SessionApp app : todo) {
            ApplicationKind kind = byId(app.id());
            if (kind == null || kind.isOpenedByHand() || !running(kind).isEmpty()) continue;
            try {
                launch(kind, workspace);
            } catch (RuntimeException | LinkageError refused) {
                CrystalGuiCore.LOGGER.error("[cgui] '{}' could not be restored", kind.id(), refused);
                couldntStart(kind, null, refused);
            }
        }
    }

    /**
     * The running applications, one per kind, each with its last snapshot: what the session records. The host's
     * thread, and it never waits on an application: one with a document of its own gives the snapshot it last wrote
     * and is asked for a fresh one, which saves the session again if it changed.
     */
    public List<SessionApp> sessionApps() {
        List<SessionApp> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Application live : running) {
            String id = kindOf(live).id();
            if (!seen.add(id)) continue;
            if (documentsOf.get(live) == null) written.put(live, write(live));
            else writeDown(live, null);
            out.add(new SessionApp(id, written.getOrDefault(live, "")));
        }
        return out;
    }

    /**
     * Ends a hidden {@code application} to free what it holds, keeping its snapshot: the next open of its kind is
     * built from it, the same as the instance that went. What a cap of hidden instances does. The host's thread.
     */
    public void evict(Application application) {
        if (!running.contains(application)) return;
        writeDown(application, snapshot -> {
            if (!snapshot.isEmpty()) snapshots.put(kindOf(application).id(), snapshot);
            runtime.host().close(application);
        });
    }

    /** Each running instance's last snapshot, written on its own thread: what a session's save reads without waiting. */
    private final Map<Application, String> written = new IdentityHashMap<>();

    /**
     * Asks {@code application} to write itself down on its own thread; the text comes back on the host's thread, to
     * {@code then}, or kept as its last snapshot with the session saved again when it changed. The shell never waits
     * on an application here: the application may be waiting on the shell.
     */
    private void writeDown(Application application, @Nullable Consumer<String> then) {
        onApplication(application, () -> {
            String text = write(application);
            runtime.host().execute(() -> {
                if (!running.contains(application)) return;
                String was = written.put(application, text);
                if (then != null) then.accept(text);
                else if (!text.equals(was)) onSessionChanged.emit();
            });
        });
    }

    /** {@code application} written down, on its own thread; empty when writing it failed. */
    private String write(Application application) {
        try {
            return InstanceSnapshot.write(application, contextOf(application));
        } catch (RuntimeException failed) {
            CrystalGuiCore.LOGGER.error("[cgui] '{}' could not be written down; it will open fresh",
                    kindOf(application).id(), failed);
            return "";
        }
    }

    // ── Instances ───────────────────────────────────────────────────────────────────────────────────────────────

    /** The document {@code application} runs in, or null when it runs on the host's thread. */
    @Nullable
    public ApplicationDocument documentOf(Application application) {
        return documentsOf.get(application);
    }

    /** The document the launch that made {@code context} builds in, or null. */
    @Nullable
    public ApplicationDocument documentOf(AppContext context) {
        return contexts.get(context);
    }

    /** The application that runs in {@code document}, or null. */
    @Nullable
    public Application applicationOf(ApplicationDocument document) {
        for (Map.Entry<Application, ApplicationDocument> entry : documentsOf.entrySet()) {
            if (entry.getValue() == document) return entry.getKey();
        }
        return null;
    }

    private void requireListed(ApplicationKind kind) {
        if (!isInstalled(kind)) {
            throw new IllegalStateException("'" + kind.id() + "' is opened but not listed: add it in your jar's "
                    + "CrystalGuiPlugin (add.application(KIND)), or install it on this runtime first");
        }
    }

    /** Whether {@code kind} is installed here, by a plug-in or by {@link #install}. */
    public boolean isInstalled(ApplicationKind kind) {
        bootstrap();
        return installed.contains(kind);
    }

    /** The context {@code application} was handed, or null when it is not running here. */
    @Nullable
    public AppContext contextOf(Application application) {
        for (Map.Entry<AppContext, Application> each : instances.entrySet()) {
            if (each.getValue() == application) return each.getKey();
        }
        return null;
    }

    /** The instance {@code context} was handed to, or null once it quit. */
    @Nullable
    public Application applicationOf(AppContext context) {
        return instances.get(context);
    }

    /** The kind {@code application} was launched from. */
    public ApplicationKind kindOf(Application application) {
        ApplicationKind kind = kinds.get(application);
        if (kind == null) throw new IllegalArgumentException("not running here: " + application);
        return kind;
    }

    /** Every running instance, in launch order. */
    public List<Application> running() {
        bootstrap();
        return List.copyOf(running);
    }

    /** Every running instance of one kind. */
    public List<Application> running(ApplicationKind kind) {
        List<Application> matches = new ArrayList<>();
        for (Application live : running) {
            if (kindOf(live).id().equals(kind.id())) matches.add(live);
        }
        return matches;
    }

    @Nullable
    private Application firstRunning(ApplicationKind kind) {
        List<Application> matches = running(kind);
        return matches.isEmpty() ? null : matches.get(0);
    }

    /**
     * Drops a running instance from the list. Called by an instance from its own {@code dispose()}, and by the runtime
     * when its main window goes: a registry that learned only of what it quit would list what anyone else shut down.
     * Any thread.
     */
    public void forget(Application application) {
        runtime.host().execute(() -> forgetNow(application));
    }

    private void forgetNow(Application application) {
        // ITS STICKY NOTIFICATIONS GO WITH IT: there is nothing left to act on them.
        ApplicationKind kind = kinds.get(application);
        if (kind != null) runtime.notifications().closeFrom(kind.id());
        WorkspaceClient client = clients.remove(application);
        if (client != null) client.dispose();
        ApplicationDocument document = documentsOf.remove(application);
        contexts.values().removeIf(open -> open == document);
        runtime.host().forgotten(application, document);
        if (document != null) document.close();
        kinds.remove(application);
        lives.remove(application);
        written.remove(application);
        instances.values().remove(application);
        if (running.remove(application)) onDidChange.emit();
    }

    /** Notes a fault of {@code kindId} at {@code now} and answers how many fell within the last minute. */
    public int recordFault(String kindId, long now) {
        ArrayDeque<Long> times = recentFaults.computeIfAbsent(kindId, id -> new ArrayDeque<>());
        while (!times.isEmpty() && now - times.peekFirst() > LOOP_NANOS) times.pollFirst();
        times.addLast(now);
        return times.size();
    }

    /** Each application's own corner of a shared config directory. */
    private static CgConfigStorage scoped(ApplicationKind kind, CgConfigStorage storage) {
        return storage.scoped(CrystalGuiStorage.APPS).scoped(kind.id());
    }

    /** The same corner of {@code cache/}, sanitised: an id's colon cannot be a directory on Windows. */
    @Nullable
    private static Path cacheFor(ApplicationKind kind, @Nullable Path cacheRoot) {
        if (cacheRoot == null) return null;
        return cacheRoot.resolve(CrystalGuiStorage.APPS).resolve(kind.id().replace(':', '.').replace('/', '.'));
    }
}
