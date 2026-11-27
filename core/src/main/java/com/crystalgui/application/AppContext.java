package com.crystalgui.application;

import java.nio.file.Path;
import java.util.function.Consumer;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import com.crystalgraphics.storage.config.CgConfigStorage;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.data.DataContext;
import com.crystalgui.application.nav.Navigator;
import com.crystalgui.core.notify.NotificationService;
import com.crystalgui.fs.client.WorkspaceClient;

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
 *   <li>Storage is scoped by the kind's id, so two applications keep separate sessions and preferences. It is not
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

    AppContext(ApplicationKind kind, ApplicationRuntime runtime, CgConfigStorage storage, @Nullable Path cache,
               @Nullable WorkspaceClient workspace) {
        this.kind = kind;
        this.runtime = runtime;
        this.storage = storage;
        this.cache = cache;
        this.workspace = workspace;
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
     * Gives the runtime the state this application wants back after a restart; call it when the state changes. Any
     * thread. The last string wins; a restart with none starts clean.
     *
     * <pre>{@code
     * context.saveState(layout.toJson());
     * }</pre>
     */
    public void saveState(String state) {
        runtime.applications().rememberState(kind.id(), state);
        runtime.host().execute(() -> runtime.applications().onSessionChanged.emit());
    }

    /**
     * Hands {@code apply} the state the last session left, if there was one, before the application's first frame.
     *
     * <pre>{@code
     * context.restoreState(json -> layout.load(json));    // in the constructor
     * }</pre>
     *
     * @return whether there was state to apply
     */
    public boolean restoreState(Consumer<String> apply) {
        String state = runtime.applications().stateOf(kind.id());
        if (state == null || state.isEmpty()) return false;
        apply.accept(state);
        return true;
    }
}
