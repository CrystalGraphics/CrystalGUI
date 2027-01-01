package com.crystalgui.fs.client;

import com.crystalgui.fs.ContentHash;
import java.nio.file.Paths;
import java.nio.file.Path;
import java.util.HashMap;
import com.crystalgui.fs.CgPath;
import com.crystalgraphics.job.reply.CgPendingReply;
import com.crystalgui.fs.protocol.FsError;
import com.crystalgui.core.notify.Notifications;
import com.crystalgui.core.notify.Notification;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.core.async.SerialQueue;
import com.crystalgraphics.net.protocol.CgProtocolConnection;
import com.crystalgraphics.net.protocol.CgProtocolErrors;
import com.crystalgraphics.serialization.CgDynamicOps;
import com.crystalgraphics.storage.config.CgConfigStorage;
import com.crystalgui.core.async.Broadcast;
import com.crystalgui.core.async.UiBudget;
import com.crystalgui.core.async.UiSequence;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.core.dispose.Disposable;
import com.crystalgui.core.storage.CrystalGuiStorage;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.protocol.FsHello;
import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.fs.protocol.FsMethods;
import com.crystalgui.text.TextPoint;
import com.crystalgui.text.lang.SymbolInfo;
import com.crystalgraphics.job.reply.CgReply;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.annotation.Nullable;

/**
 * The workspace on one connection, owned by the desktop: the wire, what the server said about itself, who may do
 * what, what is watched, where backups and history are kept, and which applications are using it. One per
 * connection, on the services sequence; every application holds a {@link WorkspaceClient} of its own.
 *
 * <pre>{@code
 * // The desktop, once per connection (it rebinds on a reconnect)
 * Workspace workspace = Workspace.of(connection);
 *
 * // An application, on its own sequence: its reads, writes and events come back there
 * WorkspaceClient mine = workspace.client("Crystal");
 * mine.read(resource).then(content -> …);
 * mine.watch(folder, true).onChanged.connect(changes -> …);
 * }</pre>
 *
 * <p>Two applications with one file open agree <b>through the file</b>: a save by one is announced to the other's
 * watches at once (without the round trip), a clean copy reloads, a dirty one conflicts on its next save. Each
 * keeps its own document models.</p>
 *
 * <p>Easy to get wrong: a client is made on the sequence that will use it, since that is where its callbacks go;
 * made outside every sequence its callbacks run on the thread that delivers them. Dispose a client with its
 * application, or its watches live on.</p>
 */
public final class Workspace {

    /** Locks the service's tables: the services sequence writes them, a client may read from its own. */
    private final Object lock = new Object();
    @Nullable
    private final Executor serial;
    private volatile FsCall.Caller<Object> caller;
    private volatile CgDynamicOps<Object> ops;
    private final FsCall<Object> calls;
    private final List<WorkspaceClient> clients = new CopyOnWriteArrayList<>();

    /** The server's subscriptions, one per resource however many applications watch it. */
    private final Map<Resource, Subscription> watches = new LinkedHashMap<>();
    private final Map<String, Followed> followed = new ConcurrentHashMap<>();
    private final ContentCache cache = new ContentCache();

    // Made here and not yet shown: the window that opens one first takes it
    private final Set<String> newProjects = ConcurrentHashMap.newKeySet();

    void markNew(String project) {
        newProjects.add(project);
    }

    boolean takeNew(String project) {
        return newProjects.remove(project);
    }
    /** Writes in flight, and the changes to their files held until they settle. */
    private final Map<Resource, List<FsMessages.FileChange>> writing = new HashMap<>();
    private final Map<Resource, String> lastWritten = new HashMap<>();
    private volatile List<FsMessages.ProjectEntry> projects = List.of();
    /** What each application has unsaved, for the others' presence. */
    private final Map<WorkspaceClient, Set<Resource>> editing = new IdentityHashMap<>();

    private volatile FsHello hello = FsHello.unknown();
    private volatile boolean greeted;
    private volatile Map<String, FsMessages.ProjectCapability> capabilities = Map.of();
    private volatile Map<String, List<String>> serverOpen = Map.of();
    private volatile Map<String, List<String>> serverEditing = Map.of();

    /** Where a non-project scheme's content comes from. */
    private final Map<String, ContentProvider> providers = new ConcurrentHashMap<>();
    private final Map<ContentProvider, ContentProvider> timed = new ConcurrentHashMap<>();
    @Nullable
    private final Connection contributions;

    @Nullable
    private volatile Backup backup;

    private final SerialQueue writes = backgroundWrites();
    @Nullable
    private volatile LocalHistory history;
    @Nullable
    private volatile Function<String, CgConfigStorage> storeFor;

    private static final class Subscription {
        boolean recursive;
        final Set<WorkspaceClient> holders = Collections.newSetFromMap(new IdentityHashMap<>());
    }

    private Workspace(FsCall.Caller<Object> wire, WorkspaceClient.Subscriber subscriber, CgDynamicOps<Object> ops) {
        // The wire answers on its tick thread; the service's state belongs to the services sequence.
        this.serial = Broadcast.sequenceHere() != null ? UiSequence.services() : null;
        this.caller = wire;
        this.ops = ops;
        this.calls = new FsCall<>(homed(), ops, new Health());
        subscribe(subscriber);
        // A language module contributes at mod init, long before any world is joined, so it cannot be handed a
        // workspace: its providers are drained into this one and kept in step. @see ContentProviders
        adoptContributions();
        Connection held = null;
        try {
            held = ContentProviders.onDidChange.subscribe(this::adoptContributions);
        } catch (IllegalStateException neitherSequenceNorHost) {
            // Built on a thread nothing is delivered to (a bare test): the contributions at birth are all it sees.
        }
        this.contributions = held;
    }

    /** The workspace on this connection, created on first ask and shared by every later caller. */
    public static Workspace of(CgProtocolConnection<Object> connection) {
        return connection.attachment(Workspace.class, wire -> {
            Workspace workspace = new Workspace(wire::call, wire::onNotify, wire.ops());
            workspace.greet();
            return workspace;
        });
    }

    /** For a test, or a host with its own transport. */
    public static Workspace over(FsCall.Caller<Object> caller, WorkspaceClient.Subscriber subscriber,
                                 CgDynamicOps<Object> ops) {
        Workspace workspace = new Workspace(caller, subscriber, ops);
        workspace.greet();
        return workspace;
    }

    /** An application's handle, answering on the calling sequence. {@code name} is how others see it in presence. */
    public WorkspaceClient client(String name) {
        WorkspaceClient made = new WorkspaceClient(this, name);
        clients.add(made);
        return made;
    }

    public WorkspaceClient client() {
        return client("");
    }

    // ── Threading ───────────────────────────────────────────────────────────────────────────────

    private void onServices(Runnable task) {
        Runnable locked = () -> {
            synchronized (lock) {
                task.run();
            }
        };
        if (serial == null) locked.run();
        else serial.execute(locked);
    }

    private FsCall.Caller<Object> homed() {
        return (method, args, onResult, onError) -> caller.call(method, args,
                result -> onServices(() -> onResult.accept(result)),
                error -> onServices(() -> onError.accept(error)));
    }

    void eachClient(Consumer<WorkspaceClient> action) {
        for (WorkspaceClient each : clients) each.post(() -> action.accept(each));
    }

    // ── Facts the clients read ──────────────────────────────────────────────────────────────────

    FsCall.Caller<Object> wire() {
        return (method, args, onResult, onError) -> caller.call(method, args, onResult, onError);
    }

    CgDynamicOps<Object> ops() {
        return ops;
    }

    /** What the server said about itself. The conservative assumptions until it has answered. */
    public FsHello server() {
        return hello;
    }

    /** Whether the server has actually answered, as opposed to {@link #server()}'s assumptions. False again after a rebind. */
    public boolean hasGreeted() {
        return greeted;
    }

    Map<String, FsMessages.ProjectCapability> capabilities() {
        return capabilities;
    }

    @Nullable
    Backup backup() {
        return backup;
    }

    @Nullable
    LocalHistory history() {
        return history;
    }

    // ── The greeting ────────────────────────────────────────────────────────────────────────────

    /** Asks what this server is, and what this actor may do on it. First, because four client decisions depend on it. */
    public void greet() {
        onServices(this::greetNow);
    }

    private void greetNow() {
        calls.coalesced("hello", FsMethods.HELLO, new FsMessages.HelloRequest(FsHello.VERSION))
                .onError(error -> {
                    if (error.is(FsError.VERSION_MISMATCH)) refuse(error.detail());
                    // Everything waits on the greeting, so a server too busy to answer is asked again
                    else if (error.is(CgProtocolErrors.TIMEOUT)) greet();
                })
                .then(answer -> {
                    if (answer == null) return;
                    if (answer.protocolVersion() != FsHello.VERSION) {
                        refuse("the server speaks workspace protocol " + answer.protocolVersion()
                                + " and this client " + FsHello.VERSION);
                        return;
                    }
                    hello = answer;
                    greeted = true;
                    // The greeting names this workspace, which is what its backups and history are filed under.
                    if (!answer.workspaceId().isEmpty()) useIdentity(answer.workspaceId());
                    eachClient(client -> client.onDidGreet.emit(answer));
                    askCapabilities();
                });
    }

    /** Says why nothing in this workspace will work: one notice, not a failure per request. */
    private void refuse(String why) {
        CrystalGuiCore.LOGGER.warn("[cgui-fs] {}", why);
        Notifications.show(Notification.error("This server's CrystalGUI is a different version").withDetail(why));
    }

    private void askCapabilities() {
        calls.coalesced("capabilities", FsMethods.CAPABILITIES, new FsMessages.PathRequest(""))
                .then(answer -> {
                    if (answer != null) applyCapabilities(answer);
                });
    }

    // ── Where unsaved work and history are kept ─────────────────────────────────────────────────

    /**
     * Tells the service how to find a store for a workspace's identity: the desktop's, once. With it the greeting
     * is all a workspace needs to file its backups.
     */
    public Workspace useStores(@Nullable Function<String, CgConfigStorage> stores) {
        this.storeFor = stores;
        if (stores != null && greeted && !hello.workspaceId().isEmpty()) useIdentity(hello.workspaceId());
        return this;
    }

    /**
     * Files backups and history under {@code identity}. The first identity wins: a workspace is one thing however
     * many applications ask. An application whose server never named it passes the hash of its projects.
     */
    public void useIdentity(String identity) {
        Function<String, CgConfigStorage> stores = storeFor;
        if (stores == null || backup != null) return;
        setStorage(stores.apply(identity));
    }

    /** Where unsaved work and per-save history are kept; without one there is no hot exit and no timeline. */
    public Workspace setStorage(@Nullable CgConfigStorage storage) {
        // A DIRECTORY EACH, and not tidiness: both stores own everything in the store they are given --
        // Backup#discardAll clears it, LocalHistory sweeps it to a file cap.
        if (backup != null) writes.flush();
        this.backup = storage == null ? null : new Backup(storage.scoped(CrystalGuiStorage.BACKUPS), writes);
        this.history = storage == null ? null : new LocalHistory(storage.scoped(CrystalGuiStorage.HISTORY), writes);
        cache.store(storage == null ? null : storage.scoped(CrystalGuiStorage.CONTENT), writes);
        return this;
    }

    // ── Content providers ───────────────────────────────────────────────────────────────────────

    private void adoptContributions() {
        for (ContentProviders.Contribution contribution : ContentProviders.all()) {
            // A scheme registered directly on this workspace wins: it was registered against this server,
            // and a contribution is a process-wide default.
            providers.putIfAbsent(contribution.scheme(), contribution.provider());
        }
    }

    Disposable registerScheme(String scheme, ContentProvider provider) {
        providers.put(scheme, provider);
        return () -> providers.remove(scheme, provider);
    }

    @Nullable
    ContentProvider providerFor(Resource resource) {
        if (resource == null) return null;
        ContentProvider provider = providers.get(resource.scheme());
        // ONE WRAPPER PER PROVIDER, kept: a fresh one per call would allocate on a path the dock takes per tab.
        return provider == null ? null : timed.computeIfAbsent(provider, Timed::new);
    }

    List<ContentProvider> providers() {
        return List.copyOf(providers.values());
    }

    /**
     * Times a provider's <b>synchronous</b> answers against the frame budget: the cost is behind the callee's
     * signature ({@code symbolOf} reads like a getter and was measured at 761 ms the first time it was asked), and
     * this is the one door every reader goes through. @see UiBudget
     */
    private static final class Timed implements ContentProvider {

        private final ContentProvider delegate;

        Timed(ContentProvider delegate) {
            this.delegate = delegate;
        }

        @Override
        public CgReply<byte[]> read(Resource resource) {
            return delegate.read(resource);
        }

        @Override
        public CgReply<TextPoint> locate(Resource resource, String member) {
            return delegate.locate(resource, member);
        }

        @Override
        public CgReply<String> write(Resource resource, byte[] content) {
            return delegate.write(resource, content);
        }

        @Override
        public CgReply<FileOperations.Content> load(Resource resource) {
            return delegate.load(resource);
        }

        @Override
        public CgReply<String> write(Resource resource, byte[] content, @Nullable String expected) {
            return delegate.write(resource, content, expected);
        }

        @Override
        public @Nullable Path diskPath(Resource resource) {
            return delegate.diskPath(resource);
        }

        @Override
        public String stamp(Resource resource) {
            return delegate.stamp(resource);
        }

        @Override
        @Nullable
        public Watcher watch(Resource resource) {
            return delegate.watch(resource);
        }

        @Override
        public Disposable onDidResolveSymbol(Consumer<Resource> listener) {
            return delegate.onDidResolveSymbol(listener);
        }

        @Override
        @Nullable
        public SymbolInfo symbolOf(Resource resource) {
            long started = UiBudget.begin();
            try {
                return delegate.symbolOf(resource);
            } finally {
                UiBudget.end(started, "symbolOf " + resource);
            }
        }

        @Override
        @Nullable
        public String displayName(Resource resource) {
            long started = UiBudget.begin();
            try {
                return delegate.displayName(resource);
            } finally {
                UiBudget.end(started, "displayName " + resource);
            }
        }

        @Override
        public String languageFileName(Resource resource) {
            long started = UiBudget.begin();
            try {
                return delegate.languageFileName(resource);
            } finally {
                UiBudget.end(started, "languageFileName " + resource);
            }
        }

        @Override
        public boolean isReadOnly(Resource resource) {
            return delegate.isReadOnly(resource);
        }
    }

    // ── Watches ─────────────────────────────────────────────────────────────────────────────────

    /** An application asks for a watch: the first holder, of any application, subscribes on the server. */
    void watch(WorkspaceClient who, Resource resource, boolean recursive) {
        onServices(() -> {
            Subscription have = watches.get(resource);
            boolean send = have == null;
            if (have == null) {
                have = new Subscription();
                watches.put(resource, have);
            }
            have.recursive |= recursive;
            have.holders.add(who);
            if (send) sendWatch(resource);
            presenceMoved();
        });
    }

    /** An application let go of a watch: the last holder unsubscribes. */
    void unwatch(WorkspaceClient who, Resource resource) {
        onServices(() -> {
            Subscription have = watches.get(resource);
            if (have == null) return;
            have.holders.remove(who);
            if (have.holders.isEmpty()) {
                watches.remove(resource);
                if (resource.isProject() && !resource.asPath().isProjectRoot()) {
                    calls.send(FsMethods.CLOSE, new FsMessages.PathRequest(resource.toString()));
                }
            }
            presenceMoved();
        });
    }

    /** Follows the resource's project, and says a file in it is open. */
    private void sendWatch(Resource resource) {
        CgPath path = resource.asPath();
        if (path == null) return;
        follow(path.project());
        if (!path.isProjectRoot()) calls.send(FsMethods.OPEN, new FsMessages.PathRequest(resource.toString()));
    }

    /**
     * This project's tree, kept current from now on. The same copy every time it is asked for.
     *
     * <pre>{@code
     * workspace.follow("notes").then(copy -> show(copy.children("")));
     * }</pre>
     */
    public CgReply<ProjectCopy> follow(String project) {
        synchronized (lock) {
            Followed known = followed.get(project);
            if (known != null) return known.ready;
            Followed made = new Followed(new ProjectCopy(project));
            followed.put(project, made);
            subscribe(made);
            return made.ready;
        }
    }

    /** The copy of a project that is followed, or null. */
    @Nullable
    public ProjectCopy copy(String project) {
        synchronized (lock) {
            Followed known = followed.get(project);
            return known == null ? null : known.copy;
        }
    }

    /** Shows a create in its project's copy, and answers the folders that now differ. */
    List<CgPath> expectCreated(Object by, Resource resource, boolean directory, byte[] content, String author) {
        CgPath path = resource.asPath();
        ProjectCopy copy = path == null || path.isProjectRoot() ? null : copy(path.project());
        if (copy == null || copy.entry(path.path()) != null) return List.of();
        String version = directory ? "" : ContentHash.of(content);
        // Held already, so opening it asks for nothing
        if (!directory) cache.put(version, content);
        copy.expect(by, path.path(), new FsMessages.TreeEntry(path.path(), directory, directory ? 0 : content.length,
                System.currentTimeMillis(), version, author));
        return List.of(path.parent());
    }

    List<CgPath> expectRemoved(Object by, Resource resource) {
        CgPath path = resource.asPath();
        ProjectCopy copy = path == null || path.isProjectRoot() ? null : copy(path.project());
        if (copy == null) return List.of();
        for (FsMessages.TreeEntry each : copy.subtree(path.path())) copy.expect(by, each.path(), null);
        return List.of(path.parent());
    }

    List<CgPath> expectMoved(Object by, Resource from, Resource to, boolean keep) {
        CgPath source = from.asPath(), target = to.asPath();
        if (source == null || target == null || source.isProjectRoot() || target.isProjectRoot()) return List.of();
        ProjectCopy had = copy(source.project()), gets = copy(target.project());
        if (had == null || gets == null) return List.of();
        List<FsMessages.TreeEntry> moved = had.subtree(source.path());
        if (!keep) for (FsMessages.TreeEntry each : moved) had.expect(by, each.path(), null);
        for (FsMessages.TreeEntry each : moved) {
            String at = target.path() + each.path().substring(source.path().length());
            gets.expect(by, at, new FsMessages.TreeEntry(at, each.directory(), each.size(), each.mtime(), each.hash(),
                    each.author()));
        }
        return source.parent().equals(target.parent()) ? List.of(source.parent())
                : List.of(source.parent(), target.parent());
    }

    void settled(Object by, List<CgPath> folders, boolean done) {
        for (CgPath folder : folders) {
            ProjectCopy copy = copy(folder.project());
            if (copy == null) continue;
            if (done) copy.confirm(by);
            else copy.refuse(by);
        }
    }

    private static final class Followed {
        final ProjectCopy copy;
        CgPendingReply<ProjectCopy> ready = new CgPendingReply<>(null);

        Followed(ProjectCopy copy) {
            this.copy = copy;
        }
    }

    private void subscribe(Followed each) {
        ProjectCopy copy = each.copy;
        calls.send(FsMethods.SUBSCRIBE,
                        new FsMessages.SubscribeRequest(copy.project(), copy.epoch(), copy.revision()))
                .onError(error -> {
                    // The first read of a large project can outlast a request's deadline, and the server
                    // still finishes it: ask again rather than leave the project empty
                    if (error.is(CgProtocolErrors.TIMEOUT) && followed.get(copy.project()) == each) {
                        subscribe(each);
                        return;
                    }
                    // Asked for afresh next time
                    followed.remove(copy.project(), each);
                    each.ready.fail(error);
                })
                .then(delta -> {
                    applyDelta(delta);
                    if (!each.ready.isDone()) each.ready.resolve(copy);
                });
    }

    private void applyDelta(FsMessages.ProjectDelta delta) {
        Followed each = followed.get(delta.project());
        if (each == null) return;
        List<FsMessages.FileChange> changes = each.copy.apply(delta);
        List<FsMessages.FileChange> now = new ArrayList<>(changes.size());
        for (FsMessages.FileChange change : changes) {
            List<FsMessages.FileChange> held = writing.get(Resource.parse(change.path()));
            // Perhaps our own write, seen before its answer: settled when the answer is
            if (held != null) held.add(change);
            else now.add(change);
        }
        if (!now.isEmpty()) changed(now);
    }

    Runnable writingTo(Resource resource) {
        synchronized (lock) {
            writing.computeIfAbsent(resource, key -> new ArrayList<>());
        }
        return () -> onServices(() -> {
            List<FsMessages.FileChange> held = writing.remove(resource);
            if (held == null || held.isEmpty()) return;
            String ours = lastWritten.get(resource);
            held.removeIf(change -> change.kind() == FsMessages.ChangeKind.MODIFIED && change.etag().equals(ours));
            if (!held.isEmpty()) changed(held);
        });
    }

    void wrote(Resource resource, String version, byte[] content) {
        CgPath path = resource.asPath();
        if (path == null) return;
        cache.put(version, content);
        synchronized (lock) {
            lastWritten.put(resource, version);
            Followed each = followed.get(path.project());
            if (each != null) each.copy.written(path.path(), version, content.length);
        }
    }

    @Nullable
    FileOperations.Content cached(Resource resource) {
        CgPath path = resource.asPath();
        if (path == null) return null;
        ProjectCopy copy = copy(path.project());
        FsMessages.TreeEntry entry = copy == null ? null : copy.entry(path.path());
        if (entry == null || entry.directory() || entry.hash().isEmpty()) return null;
        byte[] content = cache.get(entry.hash());
        return content == null ? null : new FileOperations.Content(content, entry.hash());
    }

    ContentCache cache() {
        return cache;
    }

    /** The server's projects, as last heard; empty before the first {@link WorkspaceClient#projects()}. */
    public List<FsMessages.ProjectEntry> projects() {
        return projects;
    }

    /** The folders of the projects whose server is on this computer, by id. */
    private final Map<String, String> folders = new ConcurrentHashMap<>();

    void heardFolders(List<FsMessages.ProjectEntry> now) {
        for (FsMessages.ProjectEntry entry : now) {
            if (entry.folder().isEmpty()) folders.remove(entry.id());
            else folders.put(entry.id(), entry.folder());
        }
    }

    boolean onThisComputer() {
        return !folders.isEmpty();
    }

    @Nullable
    Path folderOf(String project) {
        String folder = folders.get(project);
        return folder == null ? null : Paths.get(folder);
    }

    private void heardProjects(List<FsMessages.ProjectEntry> now) {
        projects = List.copyOf(now);
        heardFolders(now);
        eachClient(client -> client.onDidChangeProjects.emit());
    }

    // ── What the server pushes ──────────────────────────────────────────────────────────────────

    private void subscribe(WorkspaceClient.Subscriber subscriber) {
        CgDynamicOps<Object> wireOps = ops;
        subscriber.subscribe(FsMethods.PROJECT_CHANGED, args -> {
            FsMessages.ProjectDelta delta = FsMessages.PROJECT_DELTA.decode(wireOps, args.encode());
            onServices(() -> applyDelta(delta));
        });
        subscriber.subscribe(FsMethods.PROJECTS_CHANGED, args -> {
            FsMessages.ProjectsResponse n = FsMessages.PROJECTS_RESPONSE.decode(wireOps, args.encode());
            onServices(() -> heardProjects(n.projects()));
        });
        subscriber.subscribe(FsMethods.TEXT_STATE, args -> {
            FsMessages.TextState state = FsMessages.TEXT_STATE.decode(wireOps, args.encode());
            onServices(() -> eachClient(client -> client.onDidChangeText.emit(state)));
        });
        subscriber.subscribe(FsMethods.TEXT_PEER, args -> {
            FsMessages.TextPeer peer = FsMessages.TEXT_PEER.decode(wireOps, args.encode());
            onServices(() -> eachClient(client -> client.onDidMovePeer.emit(peer)));
        });
        subscriber.subscribe(FsMethods.PRESENCE, args -> {
            FsMessages.PresenceNotification n = FsMessages.PRESENCE_NOTIFICATION.decode(wireOps, args.encode());
            onServices(() -> applyPresence(n));
        });
        subscriber.subscribe(FsMethods.CAPABILITIES.name(), args -> {
            FsMessages.CapabilitiesNotification n = FsMessages.CAPABILITIES_NOTIFICATION.decode(wireOps, args.encode());
            onServices(() -> applyCapabilities(n));
        });
    }

    private void changed(List<FsMessages.FileChange> changes) {
        for (FsMessages.FileChange change : changes) {
            // A RENAME CONCERNS THE STORES TOO: a file is usually renamed while nothing has it open, and then
            // nothing is left to notice. This is the one place every change arrives.
            if (change.kind() == FsMessages.ChangeKind.RENAMED && !change.from().isEmpty()) {
                moveStores(Resource.parse(change.from()), Resource.parse(change.path()));
            }
        }
        eachClient(client -> client.deliver(changes));
    }

    private void moveStores(Resource from, Resource to) {
        Backup b = backup;
        LocalHistory h = history;
        if (b != null) b.rename(from, to);
        if (h != null) h.rename(from, to);
    }

    /**
     * A save, a create or a delete one application made, announced to every <em>other</em> application's watches
     * now: the server announces it to all of them a round trip later, which an etag already makes harmless.
     */
    void fanOut(WorkspaceClient source, FsMessages.FileChange change) {
        for (WorkspaceClient each : clients) {
            if (each != source) each.post(() -> each.deliver(List.of(change)));
        }
    }

    private void applyCapabilities(FsMessages.CapabilitiesNotification notification) {
        Map<String, FsMessages.ProjectCapability> next = new LinkedHashMap<>();
        for (FsMessages.ProjectCapability capability : notification.capabilities()) {
            next.put(capability.project(), capability);
        }
        capabilities = Collections.unmodifiableMap(next);
        eachClient(WorkspaceClient::capabilitiesMoved);
    }

    private void applyPresence(FsMessages.PresenceNotification notification) {
        Map<String, List<String>> open = new LinkedHashMap<>();
        Map<String, List<String>> typing = new LinkedHashMap<>();
        for (FsMessages.PresenceEntry entry : notification.entries()) {
            open.computeIfAbsent(entry.path(), key -> new ArrayList<>()).add(entry.who());
            if (entry.editing()) typing.computeIfAbsent(entry.path(), key -> new ArrayList<>()).add(entry.who());
        }
        serverOpen = open;
        serverEditing = typing;
        presenceMoved();
    }

    private void presenceMoved() {
        eachClient(WorkspaceClient::presenceMoved);
    }

    // ── Presence: the server's peers, and the other applications on this client ─────────────────

    /** Who else has {@code resource} open: the server's peers, then the other applications here. */
    List<String> whoElseHasOpen(WorkspaceClient me, Resource resource) {
        List<String> out = new ArrayList<>(serverOpen.getOrDefault(resource.toString(), List.of()));
        synchronized (lock) {
            Subscription have = watches.get(resource);
            if (have != null) {
                for (WorkspaceClient other : have.holders) {
                    if (other != me && !other.name().isEmpty() && !out.contains(other.name())) out.add(other.name());
                }
            }
        }
        return out;
    }

    /** Who has unsaved changes to {@code resource}: the server's peers, then the other applications here. */
    List<String> whoIsEditing(WorkspaceClient me, Resource resource) {
        List<String> out = new ArrayList<>(serverEditing.getOrDefault(resource.toString(), List.of()));
        synchronized (lock) {
            for (Map.Entry<WorkspaceClient, Set<Resource>> each : editing.entrySet()) {
                WorkspaceClient other = each.getKey();
                if (other != me && !other.name().isEmpty() && each.getValue().contains(resource)
                        && !out.contains(other.name())) {
                    out.add(other.name());
                }
            }
        }
        return out;
    }

    void noteEditing(WorkspaceClient who, Resource resource, boolean dirty) {
        onServices(() -> {
            Set<Resource> mine = editing.computeIfAbsent(who, key -> new LinkedHashSet<>());
            if (dirty ? mine.add(resource) : mine.remove(resource)) presenceMoved();
        });
    }

    // ── Reconnect ───────────────────────────────────────────────────────────────────────────────

    /** The wire moved: re-asks the greeting and re-subscribes everything watched. */
    public void rebind(CgProtocolConnection<Object> connection) {
        rebind(connection::call, connection::onNotify, connection.ops());
    }

    public void rebind(FsCall.Caller<Object> next, WorkspaceClient.Subscriber subscriber, CgDynamicOps<Object> nextOps) {
        onServices(() -> {
            // NOT A NEW OBJECT: every application holds a client of this one. What moves is where its calls go and
            // who it is listening to. A subscription is an intent to be re-issued, never a record to be trusted:
            // "already asked" is a fact about a peer, and a reconnect is a different one.
            this.caller = next;
            this.ops = nextOps;
            calls.rebind(homed());
            subscribe(subscriber);
            capabilities = Map.of();
            serverOpen = Map.of();
            serverEditing = Map.of();
            greeted = false;
            greetNow();
            // Each project from the revision its copy is at, so only what changed meanwhile is sent
            for (Followed each : new ArrayList<>(followed.values())) subscribe(each);
            for (Resource resource : new ArrayList<>(watches.keySet())) sendWatch(resource);
            eachClient(WorkspaceClient::wireMoved);
        });
    }

    /** Detaches an application's client: its watches are released and others stop seeing it. */
    void release(WorkspaceClient client) {
        clients.remove(client);
        onServices(() -> {
            for (Resource resource : new ArrayList<>(watches.keySet())) unwatch(client, resource);
            editing.remove(client);
            presenceMoved();
        });
    }

    /** How many applications hold a client now. */
    public int clientCount() {
        return clients.size();
    }

    /** Stops listening for contributions. The wire is the connection's. */
    public void dispose() {
        if (contributions != null) contributions.disconnect();
        for (WorkspaceClient each : new ArrayList<>(clients)) each.dispose();
    }

    /** The store writes' queue, which finishes what is left when the process exits. */
    private static SerialQueue backgroundWrites() {
        SerialQueue queue = SerialQueue.on(JobScheduler::shared);
        Runtime.getRuntime().addShutdownHook(new Thread(queue::flush, "cgui-store-flush"));
        return queue;
    }
}
