package com.crystalgui.fs.server;

import com.crystalgui.fs.project.SourceRoots;
import com.crystalgraphics.mc.CgHotReload;
import com.crystalgraphics.util.io.CgIO;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import com.crystalgraphics.net.protocol.CgProtocolConnection;
import com.crystalgraphics.net.protocol.CgProtocols;
import com.crystalgraphics.serialization.CgCodec;
import com.crystalgraphics.serialization.CgPlainOps;
import com.crystalgraphics.serialization.CgStateMap;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.fs.CgFileSystemException;
import com.crystalgui.fs.project.ProjectFolders;
import com.crystalgui.fs.project.ProjectProvider;
import com.crystalgui.fs.project.ProjectRegistry;
import com.crystalgui.fs.project.WorkspaceProject;
import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.fs.protocol.FsMethods;
import com.crystalgui.fs.provider.LocalFileSystem;

/**
 * <b>A server serving its projects over the wire</b> - bind a connection to it and that peer can list,
 * create, read, write and watch.
 *
 * <p>Answer three questions through {@link Host} - <em>where</em> the projects are, <em>who</em> a peer
 * is, and <em>what</em> they may do - and this provides the rest: a {@link WorkspaceBinding} per
 * connection, one shared {@link WatchHub}, the change and presence fan-outs and per-peer cleanup. Every
 * folder of {@link Host#root} is a project ({@link ProjectFolders}); with none at all, one called
 * {@value #DEFAULT_PROJECT_ID} is made.</p>
 *
 * <pre>{@code
 * WorkspaceHost host = new WorkspaceHost(myHost);
 * host.contribute();             // once: every connection from now on can reach the projects
 * host.tick(1f / 20f);           // each server tick
 * host.forget(peer);             // when a player leaves
 * host.reset();                  // when the server stops
 * }</pre>
 */
public final class WorkspaceHost {

    /** What only a platform can answer. Three questions; everything else is this class's. */
    public interface Host {
        /** Where this host's disk work runs. A test answers {@link FileLane#inline()}. */
        default FileLane files() {
            return FileLane.background();
        }


        /**
         * Where the workspace lives, or null while that is not yet knowable.
         *
         * <p>Asked on every attempt until it answers, because "no world loaded yet" and "no workspace
         * on this host" are the same shape from here and only one of them is permanent.</p>
         */
        @Nullable
        Path root();

        /** Projects besides the folders of {@link #root}, such as one opened from elsewhere. Ids must not collide. */
        default List<ProjectProvider> providers() {
            return Collections.emptyList();
        }

        /** Who may do what. @see WorkspacePermission */
        WorkspacePermission permission();

        /**
         * Who may RUN this workspace's files, and where.
         *
         * <p>A different question from {@link #permission}, which says what may be done to a file:
         * this says what may be done with what is in one. A server that lets everybody read and only
         * operators write may still let nobody run anything in their own client.</p>
         *
         * <p>Defaults to {@link WorkspaceService.ScriptingPolicy#LIVE}, which is what every host meant
         * before the question existed — an in-process workspace and a single-player world are the
         * player's own machine.</p>
         */
        default WorkspaceService.ScriptingPolicy scripting() {
            return WorkspaceService.ScriptingPolicy.LIVE;
        }

        /** What to call a peer — for a permission check, for presence, and for an audit line. */
        WorkspaceActor actorFor(Object peer);
    }

    /**
     * What a workspace never lists and never watches.
     *
     * <p>Version-control metadata and build output: large, uninteresting, and on Linux the reason a
     * watcher runs out of inotify handles. A default rather than a rule — a host serving somewhere else
     * says what its own project excludes.</p>
     *
     * <p><b>And what other editors leave lying about.</b> A backup or swap file is written beside the
     * real one and taken away again moments later, so watching it makes one edit two events and tells
     * somebody about a file that was never theirs. Unlike an atomic write's own temp — which is ours,
     * is never content, and is filtered where it is created — these are genuinely somebody's files, so
     * they are a default a project can override rather than a rule it cannot.</p>
     */
    public static final List<String> DEFAULT_EXCLUDES = Arrays.asList(
            ".git", ".gradle", ".crystalgui", "build", "out", "node_modules", "*.class",
            "*~", "*.swp", "*.swo", ".#*", ".DS_Store", "Thumbs.db");

    /** Seconds between sweeps of peers whose connection has gone. */
    private static final float CLEANUP_SECONDS = 0.5f;

    private final List<String> excludes;
    private final Host host;

    private final Map<Object, WorkspaceBinding<Object>> boundPeers = new ConcurrentHashMap<>();
    private final Map<Object, CgProtocolConnection<Object>> connections = new ConcurrentHashMap<>();

    private volatile WorkspaceService service;
    private WatchHub hub;
    /** The project whose files this process loads by name. */
    /** The asset namespace mounted for each project, and what it was mounted from. */
    private final Map<String, Path> mounted = new ConcurrentHashMap<>();
    @Nullable
    private volatile ProjectRegistry registry;
    private float untilCleanup = CLEANUP_SECONDS;

    /**
     * The id for a host that serves <b>one</b> workspace project, which is every host today.
     *
     * <p>It is part of a saved {@code Resource} — a project path keeps its exact text — so two hosts
     * answering it differently means a document saved on one does not resolve on the other. They did:
     * {@code minecraft.workspace} on 1.7.10 and {@code workspace} on 1.20.x, each internally consistent
     * and so invisible to every test. A record naming the old id is discarded rather than migrated,
     * which is this project's standing policy for an arrangement nobody chose.</p>
     */
    public static final String DEFAULT_PROJECT_ID = "workspace";

    public WorkspaceHost(Host host) {
        this(DEFAULT_EXCLUDES, host);
    }

    public WorkspaceHost(List<String> excludes, Host host) {
        this.excludes = excludes;
        this.host = host;
        this.files = host.files();
    }

    private final FileLane files;

    @Nullable
    private ProjectManager manager;

    /**
     * Offers the workspace to every connection this process opens as a server.
     *
     * <p>Server-sided at the contribution, not at the call: a client end must not host a workspace — it
     * is the consumer — and without the split a single-player process would serve itself from its own
     * client end as well, both ends answering {@code fs.*} on one wire.</p>
     */
    public void contribute() {
        CgProtocols.server("workspace", this::bind);
        CrystalGuiCore.LOGGER.info("[cgui-fs] workspace contributed to the protocol");
    }

    private void bind(CgProtocolConnection<Object> connection) {
        Object peer = connection.peer();   // non-null: CgProtocols.server only binds where there is one
        WorkspaceService live = service();
        if (live == null) return;

        WorkspaceBinding<Object> binding = new WorkspaceBinding<>(
                live, hub, host.actorFor(peer), peer, CgPlainOps.INSTANCE);
        binding.runFilesOn(files).projectsFrom(manager).installOn(connection);
        boundPeers.put(peer, binding);
        connections.put(peer, connection);
        CrystalGuiCore.LOGGER.info("[cgui-fs] workspace bound for {}", host.actorFor(peer).id());
    }

    /** The service, built on the first connection that finds a root. Null until then. */
    @Nullable
    public synchronized WorkspaceService service() {
        if (service != null) return service;
        Path root = host.root();
        if (root == null) return null;

        ProjectFolders folders = new ProjectFolders(root, excludes);
        ProjectRegistry projects = new ProjectRegistry().register(folders);
        for (ProjectProvider provider : host.providers()) projects.register(provider);
        if (projects.all().isEmpty()) seed(folders);
        registry = projects;
        service = new WorkspaceService(projects, new LocalFileSystem(projects), host.permission(),
                new DiskTrash(root.resolve(".crystalgui/trash")))
                .setScriptingPolicy(host.scripting())
                .setWorkspaceId(identityOf(root))
                .setProjectFolders(folders, made -> files.onServer(() -> mount(made)));
        CrystalGuiCore.LOGGER.info("[cgui-fs] serving the projects in {}", root);

        // The watcher comes with the filesystem -- one source per project root, opened as roots appear.
        // It was assembled here, which meant anything building a service without this class got none.
        // @see CgFileSystem#eventSource
        hub = new WatchHub(service);
        manager = new ProjectManager(service, host.files())
                .onDelta((peer, delta) -> push(peer, FsMethods.PROJECT_CHANGED, FsMessages.PROJECT_DELTA, delta))
                .onListChanged(peer -> {
                    WorkspaceBinding<Object> binding = boundPeers.get(peer);
                    if (binding != null) {
                        push(peer, FsMethods.PROJECTS_CHANGED, FsMessages.PROJECTS_RESPONSE, binding.projects());
                    }
                });

        mountAll();
        service.onWritten(path -> files.onServer(() -> {
            List<String> in = path.segments(), under = Arrays.asList(SourceRoots.RESOURCES.split("/"));
            if (in.size() <= under.size() || !in.subList(0, under.size()).equals(under)) return;
            CgHotReload.saved(CgIO.projectNamespace(path.project()) + ":"
                    + String.join("/", in.subList(under.size(), in.size())));
        }));
        return service;
    }

    /** Whatever runs in this process loads each project's files by name from here on, and hears of each save. */
    private void mountAll() {
        ProjectRegistry projects = registry;
        if (projects == null) return;
        for (WorkspaceProject project : projects.all()) mount(project);
    }

    private void mount(WorkspaceProject project) {
        String namespace = project.assetNamespace();
        if (project.resources().equals(mounted.get(namespace))) return;
        Path before = CgIO.mounts().get(namespace);
        if (before != null && !before.equals(project.resources())) {
            CrystalGuiCore.LOGGER.warn("[cgui-fs] {} is {} from now on, and no longer {}: two projects have the id {}",
                    namespace, project.resources(), before, project.id());
        }
        CgIO.mount(namespace, project.resources());
        mounted.put(namespace, project.resources());
    }

    /**
     * One tick: deliver what changed, and say who is here.
     *
     * <p>Called from whatever the host's tick is. The hub decides everything about the watcher -- the
     * events, the reconcile cadence, the worker the stats run on -- once for every peer: it coalesces per
     * path and pairs a deletion and a creation carrying one etag into a RENAME, none of which can be done
     * per peer without doing it N times.</p>
     */
    public void tick(float deltaSeconds) {
        files.deliver();
        if (manager != null) manager.update(deltaSeconds);
        WatchHub live = hub;
        if (live != null) {
            try {
                fanOut(live.update(serverActor(), deltaSeconds));
            } catch (RuntimeException failed) {
                CrystalGuiCore.LOGGER.error("[cgui-fs] watcher update failed: {}", failed.getMessage());
            }
        }

        // AND WHO IS HERE, on the same tick and for the same reason: presence is what stops two people
        // finding out they were both editing when the second one saves and is refused.
        fanOutPresence();

        untilCleanup -= deltaSeconds;
        if (untilCleanup > 0f) return;
        untilCleanup = CLEANUP_SECONDS;
        // A project folder added on disk since
        mountAll();
        for (Object key : new ArrayList<>(boundPeers.keySet())) {
            if (connections.get(key) == null) boundPeers.remove(key);
        }
    }

    private <V> void push(Object peer, String method, CgCodec<V> codec, V value) {
        CgProtocolConnection<Object> connection = connections.get(peer);
        if (connection == null) return;
        try {
            connection.notify(method, new CgStateMap<>(CgPlainOps.INSTANCE, codec.encode(CgPlainOps.INSTANCE, value)));
        } catch (RuntimeException failed) {
            CrystalGuiCore.LOGGER.error("[cgui-fs] could not send {}: {}", method, failed.getMessage());
        }
    }

    /** Sends each peer its own list. A peer with nothing to hear about is absent from the map. */
    private void fanOut(Map<Object, List<FsMessages.FileChange>> byPeer) {
        for (Map.Entry<Object, WorkspaceBinding<Object>> entry : boundPeers.entrySet()) {
            CgProtocolConnection<Object> connection = connections.get(entry.getKey());
            if (connection == null) continue;
            List<FsMessages.FileChange> mine = entry.getValue().changesFor(byPeer);
            if (mine.isEmpty()) continue;
            try {
                connection.notify(FsMethods.CHANGED, new CgStateMap<>(CgPlainOps.INSTANCE,
                        FsMessages.CHANGED_NOTIFICATION.encode(CgPlainOps.INSTANCE,
                                new FsMessages.ChangedNotification(mine))));
            } catch (RuntimeException failed) {
                // One player's dispatch must not stop every other player hearing about the change.
                CrystalGuiCore.LOGGER.error("[cgui-fs] file-event dispatch failed: {}",
                        failed.getMessage());
            }
        }
    }

    /**
     * Tells each peer who else is in the files it has open.
     *
     * <p>Per peer rather than broadcast, because presence is <b>scoped to what that peer holds</b>: a
     * player hears about a file the moment somebody else opens one they have open, and hears nothing
     * about files they never asked for. The same rule the change fan-out follows, for the same reason.</p>
     */
    private void fanOutPresence() {
        for (Map.Entry<Object, WorkspaceBinding<Object>> entry : boundPeers.entrySet()) {
            CgProtocolConnection<Object> connection = connections.get(entry.getKey());
            if (connection == null) continue;
            FsMessages.PresenceNotification mine = entry.getValue().presenceFor();
            if (mine == null) continue;
            try {
                connection.notify(FsMethods.PRESENCE, new CgStateMap<>(CgPlainOps.INSTANCE,
                        FsMessages.PRESENCE_NOTIFICATION.encode(CgPlainOps.INSTANCE, mine)));
            } catch (RuntimeException failed) {
                // One player's dispatch must not stop every other player hearing who is here.
                CrystalGuiCore.LOGGER.error("[cgui-fs] presence dispatch failed: {}",
                        failed.getMessage());
            }
        }
    }

    /**
     * An actor for the SERVER's own re-stat, which is not any one player's.
     *
     * <p>The hub reads a file to answer whether it moved, and reading is permission-checked — so the
     * poll needs somebody to be. It is the server itself: a change is a fact about the disk, and whether
     * a given player may hear about it is decided per subscription, which is what a peer's watch list
     * already is.</p>
     */
    private static WorkspaceActor serverActor() {
        return () -> "server";
    }

    /** Forgets a peer. Called when its connection closes, or the maps grow for the life of the server. */
    public void forget(Object peer) {
        // PRESENCE FIRST, and it is the half that is visible to other players. A client that logs out
        // cleanly sends fs.unwatch for each open file; a client that crashes, times out or loses its
        // connection sends nothing at all -- so without this it is shown as still holding those files,
        // to everybody else, for the rest of the server's life. @see WorkspacePresence#left
        WorkspaceService live = service;
        if (live != null) live.presence().left(host.actorFor(peer));
        // AND ITS SUBSCRIPTIONS, or the hub goes on stat-ing files for a player who has gone.
        if (hub != null) hub.forget(peer);
        if (manager != null) manager.forget(peer);

        boundPeers.remove(peer);
        connections.remove(peer);
    }

    /** How many peers hold a workspace. Diagnostics, and what a leak would show up in. */
    public int boundPeerCount() {
        return boundPeers.size();
    }

    /**
     * Creates the workspace directory, and a README the first time.
     *
     * <p>An empty file tree and a broken file tree look identical, which is the whole reason for the
     * README: the first launch needs something in it that proves a listing crossed the wire.</p>
     */
    /**
     * A stable name for this workspace — <b>read once, written once, never derived from the path</b>.
     *
     * <p>Kept in {@code .crystalgui/workspace.id} under the root, so it survives the directory being
     * renamed or the world being copied elsewhere the way a project id survives a move. Deriving it from
     * the absolute path instead would be free and would mean a rename silently becomes a different
     * workspace: every client's arrangement, and every per-workspace record it keys, quietly starts
     * again from nothing.</p>
     *
     * <p>Inside the root rather than beside it because that is the one directory a host is guaranteed to
     * be able to write to, and the dot-prefixed name is already excluded from the listing. A read or
     * write that fails answers empty, which is the same as an older server: the client falls back to a
     * hash of the project ids and nothing is broken, only less stable.</p>
     */
    private static String identityOf(Path root) {
        Path file = root.resolve(".crystalgui").resolve("workspace.id");
        try {
            if (Files.isRegularFile(file)) {
                String stored = new String(Files.readAllBytes(file), StandardCharsets.UTF_8).trim();
                if (!stored.isEmpty()) return stored;
            }
            String minted = UUID.randomUUID().toString().replace("-", "");
            Files.createDirectories(file.getParent());
            Files.write(file, minted.getBytes(StandardCharsets.UTF_8));
            return minted;
        } catch (IOException couldNotKeepIt) {
            CrystalGuiCore.LOGGER.warn("[cgui-fs] could not keep a workspace id at {}; clients will key "
                    + "their records on the project list instead", file, couldNotKeepIt);
            return "";
        }
    }

    /** A world or server with no project gets one, so the editor has something to open. */
    private static void seed(ProjectFolders folders) {
        try {
            WorkspaceProject made = folders.create("Workspace", false, false);
            Files.write(made.root().resolve("README.md"), Arrays.asList(
                    "# CrystalGUI workspace",
                    "",
                    "This directory lives on the SERVER. The editor reaches it over the same",
                    "protocol a remote workspace uses -- the client holds no filesystem handle.",
                    "",
                    "In single-player that server is the integrated one, which is why there is only",
                    "one code path and no special case."), StandardCharsets.UTF_8);
        } catch (IOException | CgFileSystemException failed) {
            CrystalGuiCore.LOGGER.warn("Could not make the first project", failed);
        }
    }

    /** Drops everything. Called on server stop, so a reload-in-place does not inherit the old service. */
    public synchronized void reset() {
        files.finish();
        boundPeers.clear();
        connections.clear();
        // THE HANDLES FIRST. A watch is an OS handle; dropping the reference leaks one tree's worth
        // per stop, and a reload-in-place does exactly this repeatedly.
        if (manager != null) manager.close();
        manager = null;
        if (service != null) service.close();
        service = null;
        // Only what is still ours: another host may have taken a name since
        mounted.forEach((namespace, resources) -> {
            if (resources.equals(CgIO.mounts().get(namespace))) CgIO.unmount(namespace);
        });
        mounted.clear();
        registry = null;
        hub = null;
        untilCleanup = CLEANUP_SECONDS;
    }
}
