package com.crystalgui.application;

import java.util.List;
import com.crystalgui.fs.Resource;
import java.nio.file.Path;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import com.crystalgraphics.storage.config.CgConfigStorage;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.data.DataContext;
import com.crystalgui.application.nav.Navigator;
import com.crystalgui.core.notify.NotificationService;
import com.crystalgui.fs.client.WorkspaceClient;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import com.crystalgraphics.net.object.CgNetType;
import com.crystalgui.application.state.Replica;
import com.crystalgui.application.state.StateKey;
import com.crystalgui.application.session.ClientSessions;
import com.crystalgraphics.job.reply.CgReply;
import com.crystalgraphics.serialization.CgStateMap;
import java.util.function.Consumer;

/**
 * What an application is handed when it launches: its kind, the runtime it lives in, its own storage and cache, and its
 * services. The argument of {@link ApplicationKind#launch}'s factory; the registry builds it, you never do.
 *
 * <pre>{@code
 * public static final ApplicationKind KIND = ApplicationKind.define("mymod:planner").title("Planner").multiInstance().needs(WorkspaceClient.class).launch(Planner::new).build();
 *
 * Planner(AppContext app) {
 *     main = AppWindows.of(app).open(WindowSpec.titled("Planner").content(new PlannerView()));
 *     CgConfigStorage prefs = app.storage();                          // this application's own corner
 *     WorkspaceClient files = app.service(WorkspaceClient.class);    // its own client, or null with no server
 * }
 *
 * @Override
 * public void open(Resource resource) {                                // what "open with" launched it for
 *     editor.show(resource);
 * }
 * }</pre>
 *
 * <ul>
 *   <li>Storage is scoped by the kind's id, so two applications keep separate sessions and settings. It is not
 *       scoped to a workspace: ask {@code app.runtime().workspaceStore(identity)} once the server has greeted.</li>
 *   <li>What to open is not handed in: the registry calls {@link Application#open} once the application is built.</li>
 *   <li>Keep nothing in {@link #cache()} you cannot regenerate.</li>
 * </ul>
 */
public final class AppContext {

    /** The application an element belongs to, published by its view's root. @see #of */
    public static final DataKey<AppContext> DATA_KEY = DataKey.create("appContext", AppContext.class);

    private final ApplicationKind kind;
    @Nullable
    private Navigator nav;
    private final ApplicationRuntime runtime;
    private final CgConfigStorage storage;
    @Nullable
    private final Path cache;
    @Nullable
    private final WorkspaceClient workspace;

    private List<Resource> launchedWith = List.of();

    /** The theme it is in now, or null for the player's. */
    @Nullable
    private volatile String theme;

    /** Its document's sequence, where its states are read; the calling thread until its document is made. */
    private volatile Executor sequence = Runnable::run;
    private final Map<StateKey<?>, Replica<?>> states = new ConcurrentHashMap<>();

    AppContext(ApplicationKind kind, ApplicationRuntime runtime, CgConfigStorage storage, @Nullable Path cache,
               @Nullable WorkspaceClient workspace) {
        this.kind = kind;
        this.runtime = runtime;
        this.storage = storage;
        this.cache = cache;
        this.workspace = workspace;
        this.theme = kind.theme();
    }

    /** What it was launched with, which its factory may build itself around; empty for a plain launch. */
    public List<Resource> launchedWith() {
        return launchedWith;
    }

    void launchedWith(List<Resource> resources) {
        launchedWith = List.copyOf(resources);
    }

    /**
     * The application {@code element} is in: the nearest view that publishes one, outward. Null outside an application.
     * What a component placed in any page reaches its application through, with nothing passed to it.
     *
     * <pre>{@code
     * AppContext app = AppContext.of(this);      // in a widget, once it is in the tree
     * }</pre>
     */
    @Nullable
    public static AppContext of(@Nullable UIElement element) {
        return element == null ? null : DataContext.from(element).get(DATA_KEY);
    }

    /**
     * Its root navigator: where it is, and how it moves. Built by the kind's {@code routes(...)} with its view.
     *
     * @throws IllegalStateException when the kind declares no routes
     */
    /** The registry, as its document is made: where its states are read from now. */
    void sequence(Executor sequence) {
        this.sequence = sequence;
    }

    /**
     * Its state under {@code key}, which its kind declares: a {@link Replica}, read on this application's thread. It
     * holds its fields' fallbacks until its object arrives ({@code present()}).
     *
     * <pre>{@code
     * Replica<PetData> pet = app.state(PetApp.PET);
     * Replica<PetData> mother = app.state(MOTHER);
     * }</pre>
     *
     * @throws IllegalArgumentException where the kind holds no such state
     */
    @SuppressWarnings("unchecked")
    public <T> Replica<T> state(StateKey<T> key) {
        if (!kind.states().contains(key)) throw new IllegalArgumentException(kind.id() + " holds no state " + key);
        return (Replica<T>) states.computeIfAbsent(key, k -> Replica.of(key, sequence, runtime.clientThread()));
    }

    /** The replicas it has made, by key: what an inspector lists. */
    public Map<StateKey<?>, Replica<?>> replicas() {
        return Map.copyOf(states);
    }

    /** {@link #state(StateKey)} for a type that is its own key. */
    public <T> Replica<T> state(CgNetType<T> type) {
        return state(StateKey.of(type));
    }

    /**
     * A by-name call to the server's session of this application, answered by the kind's {@code onCall(name, ...)}.
     * Refused with {@code app/unhandled} where the server has no handler, and with {@code app/no_session} where no
     * server opened it.
     *
     * <pre>{@code
     * app.call("machine/search", p -> p.putString("text", query)).then(found -> show(found.getInt("found", 0)));
     * }</pre>
     */
    public CgReply<CgStateMap<Object>> call(String name, Consumer<CgStateMap<Object>> payload) {
        return ClientSessions.call(this, name, payload);
    }

    /** A by-name notice to the server's session, heard by the kind's {@code onNotify(name, ...)}. */
    public void notify(String name, Consumer<CgStateMap<Object>> payload) {
        ClientSessions.notify(this, name, payload);
    }

    /** {@code handler} with each by-name notice {@code name} the server's {@code session.notify} sends, on this thread. */
    public void onNotify(String name, Consumer<CgStateMap<Object>> handler) {
        ClientSessions.onNotify(this, name, handler);
    }

    public Navigator nav() {
        if (nav == null) throw new IllegalStateException("'" + kind.id() + "' declares no routes(...)");
        return nav;
    }

    void useNav(Navigator root) {
        this.nav = root;
    }

    /** The kind being launched: its id, name and icon. */
    public ApplicationKind kind() {
        return kind;
    }

    /** The runtime this application lives in: its stores, services and the connection. */
    public ApplicationRuntime runtime() {
        return runtime;
    }

    /** This application's own corner of the runtime's config directory. */
    public CgConfigStorage storage() {
        return storage;
    }

    /** A directory for output you can rebuild, or null; it is deleted without warning. */
    @Nullable
    public Path cache() {
        return cache;
    }

    /**
     * A service this application can use, or null. {@code WorkspaceClient} is the application's own client on the
     * workspace (null with no server); anything else is the runtime's, if it has been made.
     */
    @Nullable
    public <T> T service(Class<T> type) {
        if (type == WorkspaceClient.class) return type.cast(workspace);
        return runtime.service(type);
    }

    /** The runtime's service of {@code type}, made with {@code create} if it is not yet. */
    public <T> T service(Class<T> type, Supplier<? extends T> create) {
        return runtime.service(type, create);
    }

    /** Where this application's notices go. */
    public NotificationService notifications() {
        return runtime.notifications();
    }

    /**
     * Says what this application is doing while it opens, for a player who has waited long enough to wonder: shown on its
     * loading view after two seconds. Any thread.
     *
     * <pre>{@code
     * Album(AppContext app) {
     *     app.loading("Finding your music");
     *     List<Path> files = find();
     *     for (int i = 0; i < files.size(); i++) {
     *         app.loading("Reading " + files.size() + " albums", i / (float) files.size());
     *         read(files.get(i));
     *     }
     * }
     * }</pre>
     *
     * <ul>
     *   <li>A quick launch never shows it: say it anyway.</li>
     *   <li>Nothing once the application is on show, unless its page waits for its state.</li>
     * </ul>
     */
    public void loading(String doing) {
        loading(doing, Float.NaN);
    }

    /** As {@link #loading(String)}, {@code progress} of the way through, 0 to 1: the light round its icon fills with it. */
    public void loading(String doing, float progress) {
        runtime.host().execute(() -> runtime.host().loading(this, doing, progress));
    }

    /**
     * Ends this application as its host's close gesture does: a window's X, a screen's Escape. Any thread.
     *
     * <pre>{@code
     * close.onPressed.connect(app::close);
     * }</pre>
     */
    public void close() {
        runtime.host().execute(() -> {
            Application application = runtime.applications().applicationOf(this);
            if (application != null) runtime.host().close(application);
        });
    }

    /**
     * Puts this application in another theme while it runs: what it shows, its popups, and its windows' frames. Any thread.
     *
     * <pre>{@code
     * dark.onPressed.connect(() -> app.setTheme("mymod:midnight"));
     * reset.onPressed.connect(() -> app.setTheme(app.kind().theme()));    // the one it starts in
     * follow.onPressed.connect(() -> app.setTheme(null));                 // the player's
     * }</pre>
     *
     * <ul>
     *   <li>It is not kept: the next launch starts in {@link ApplicationKind#theme()}. To keep a player's choice, save it
     *       and set it as the application is built.</li>
     *   <li>A window with a theme of its own ({@code AppWindow.setTheme}) keeps it.</li>
     * </ul>
     */
    public void setTheme(@Nullable String id) {
        theme = id;
        runtime.host().execute(() -> runtime.host().themed(this));
    }

    /** The theme this application is in, by id, or null for the player's: its kind's until {@link #setTheme}. Any thread. */
    @Nullable
    public String theme() {
        return theme;
    }

    /**
     * Puts it back where a fresh instance starts: its navigator at its start, its pages rebuilt, and
     * {@link Application#reset()} told. Any thread.
     *
     * <pre>{@code
     * newGame.onPressed.connect(app::reset);
     * }</pre>
     */
    public void reset() {
        runtime.host().execute(() -> {
            Application application = runtime.applications().applicationOf(this);
            if (application != null) runtime.applications().reset(application);
        });
    }
}
