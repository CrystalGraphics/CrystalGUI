package com.crystalgui.fs.server;

import com.crystalgraphics.net.protocol.CgCall;
import com.crystalgraphics.net.protocol.CgProtocolConnection;
import com.crystalgraphics.serialization.CgCodec;
import com.crystalgraphics.serialization.CgDynamicOps;
import com.crystalgraphics.serialization.CgStateMap;
import com.crystalgui.fs.CgFileError;
import com.crystalgui.fs.CgFileSystemException;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.project.ProjectInfo;
import com.crystalgui.fs.protocol.FsError;
import com.crystalgui.fs.protocol.FsHello;
import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.fs.protocol.FsMethods;
import com.crystalgui.fs.provider.CgFileEntry;

import java.util.function.Supplier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import org.jetbrains.annotations.Nullable;

/**
 * One connection's end of the filesystem — decode, ask the service, encode.
 *
 * <pre>{@code
 * WorkspaceBinding<T> binding = new WorkspaceBinding<>(service, hub, actor, peer, ops);
 * binding.installOn(connection);
 * }</pre>
 *
 * <p>Twenty methods over {@code fs.protocol}'s codecs, so a field written on one side is provably the
 * field read on the other. It also owns the three things that belong to one connection: the
 * {@link WorkspaceAudit} that records and rate-limits this actor's mutations, the
 * {@link RecentOperations} table that makes a write retried after a timeout idempotent, and this peer's
 * entry in the shared {@link WatchHub}.</p>
 *
 * <p><b>One per connection</b>, dying with it — which is what makes {@link #close} the single place a
 * disconnected peer's subscriptions and presence are dropped. A second server in one process, which a
 * dev environment is, gets its own.</p>
 */
public final class WorkspaceBinding<T> {

    /** How many bytes are sent inline before a read becomes a transfer the client pulls through. */
    public static final int INLINE_LIMIT = 256 * 1024;

    /** One window of a transfer. Large enough to be worth a round trip, small enough to interleave. */
    public static final int CHUNK_BYTES = 64 * 1024;

    private final WorkspaceService service;
    private final WatchHub hub;
    private final WorkspaceActor actor;
    private final Object peer;
    private final CgDynamicOps<T> ops;
    private final WorkspaceAudit audit;
    private final RecentOperations operations = new RecentOperations();

    /**
     * Open transfers, by id — <b>{@code (path, etag, size)} and never the bytes</b>.
     *
     * <p>Holding a snapshot of the whole file means four peers opening four
     * 100 MB files cost 400 MB of server heap to send bytes already on disk. Its own javadoc named the
     * ranged read as the fix; the provider serves one now.</p>
     */
    private final Map<String, Transfer> transfers = new LinkedHashMap<>();

    private final AtomicLong transferIds = new AtomicLong();

    private record Transfer(CgPath path, String etag, long size) {
    }

    /** A file as the file thread found it; {@code content} is null when it isn't sent in the answer. */
    private record Read(CgFileEntry entry, boolean unchanged, @Nullable byte[] content) {
    }

    /** Downloads one connection may have in flight. */
    private static final int MAX_TRANSFERS = 16;

    private FileLane lane = FileLane.inline();

    /** Why nothing is served, once a client of another version has greeted. */
    @Nullable
    private FsRefusal mismatch;

    @Nullable
    private ProjectManager manager;

    /** Serves subscriptions from {@code manager}, and tells it of every change made here. */
    public WorkspaceBinding<T> projectsFrom(ProjectManager manager) {
        this.manager = Objects.requireNonNull(manager, "manager");
        return this;
    }

    private void touched(CgPath path) {
        if (manager != null) manager.touched(path, actor.displayName());
    }

    /** Runs disk work on {@code lane} instead of where a request is handled. */
    public WorkspaceBinding<T> runFilesOn(FileLane lane) {
        this.lane = Objects.requireNonNull(lane, "lane");
        return this;
    }

    public WorkspaceBinding(WorkspaceService service, WatchHub hub, WorkspaceActor actor,
                            Object peer, CgDynamicOps<T> ops) {
        this(service, hub, actor, peer, ops, new WorkspaceAudit());
    }

    public WorkspaceBinding(WorkspaceService service, WatchHub hub, WorkspaceActor actor,
                            Object peer, CgDynamicOps<T> ops, WorkspaceAudit audit) {
        this.service = Objects.requireNonNull(service, "service");
        this.hub = Objects.requireNonNull(hub, "hub");
        this.actor = Objects.requireNonNull(actor, "actor");
        this.peer = Objects.requireNonNull(peer, "peer");
        this.ops = Objects.requireNonNull(ops, "ops");
        this.audit = Objects.requireNonNull(audit, "audit");
    }

    public WorkspaceAudit audit() {
        return audit;
    }

    /** Registers every method on {@code connection}. */
    public void installOn(CgProtocolConnection<T> connection) {
        installOn(connection::onRequest);
    }

    static FsMessages.ProjectEntry entry(ProjectInfo info) {
        return new FsMessages.ProjectEntry(info.id(), info.displayName(), info.sourceRoots(), info.excludes(),
                info.color());
    }

    /** Registers every method. */
    public void installOn(Registrar<T> registry) {
        FsRouter<T> router = new FsRouter<>(registry, ops, () -> lane, () -> mismatch);
        WorkspaceService trusted = service.trusted();

        router.greeting(FsMethods.HELLO, request -> {
            if (request.version() != FsHello.VERSION) {
                mismatch = new FsRefusal(FsError.VERSION_MISMATCH, "the server speaks workspace protocol "
                        + FsHello.VERSION + " and this client " + request.version());
                throw mismatch;
            }
            return hello();
        });
        router.answer(FsMethods.CAPABILITIES, request -> capabilities());
        router.file(FsMethods.PROJECTS, request -> {
            if (manager != null) manager.listen(peer);
            // The folders are read on the file thread; who may see each is asked on the server's
            return FileTask.of(trusted::projectInfos).map(read -> projects());
        });
        router.file(FsMethods.CREATE_PROJECT, request -> {
            service.authoriseCreate(actor, request.name());
            return FileTask.of(() -> trusted.createProject(actor, request.name(), request.java(), request.js()))
                    .then(made -> audit.record(actor, WorkspaceOperation.WRITE, made.root()))
                    .map(WorkspaceBinding::entry);
        });

        installProjects(router, trusted);
        installReading(router, trusted);
        installChanging(router, trusted);
        installTrash(router, trusted);
        installWatching(router, trusted);
    }

    /** The projects this actor may see. */
    public FsMessages.ProjectsResponse projects() {
        List<FsMessages.ProjectEntry> out = new ArrayList<>();
        for (ProjectInfo info : service.projects(actor)) out.add(entry(info));
        return new FsMessages.ProjectsResponse(out);
    }

    private void installProjects(FsRouter<T> router, WorkspaceService trusted) {
        router.file(FsMethods.SUBSCRIBE, request -> {
            if (manager == null) throw new CgFileSystemException(CgFileError.UNKNOWN, "this server has no projects");
            return manager.subscribe(peer, service.readable(actor, request.project()), request.epoch(),
                    request.since());
        });
        router.answer(FsMethods.UNSUBSCRIBE, request -> {
            if (manager != null) manager.unsubscribe(peer, request.path());
            return new FsMessages.EtagResponse("");
        });
        router.file(FsMethods.RENAME_PROJECT, request -> {
            service.authoriseChange(actor, request.from());
            return FileTask.of(() -> trusted.renameProject(actor, request.from(), request.to()))
                    .then(made -> audit.record(actor, WorkspaceOperation.WRITE, made.root()))
                    .map(WorkspaceBinding::entry);
        });
        router.file(FsMethods.DELETE_PROJECT, request -> {
            service.authoriseChange(actor, request.path());
            return FileTask.of(() -> {
                        trusted.deleteProject(actor, request.path());
                        return "";
                    })
                    .then(done -> audit.record(actor, WorkspaceOperation.WRITE, CgPath.ofProject(request.path())))
                    .map(FsMessages.EtagResponse::new);
        });
    }

    private void installReading(FsRouter<T> router, WorkspaceService trusted) {
        router.file(FsMethods.LIST, request -> {
            CgPath path = allowed(request.path(), WorkspaceOperation.READ);
            return FileTask.of(() -> {
                List<FsMessages.Entry> entries = new ArrayList<>();
                for (CgFileEntry entry : trusted.manifest(actor, path)) {
                    entries.add(new FsMessages.Entry(entry.name(), entry.isDirectory(), entry.size(), entry.mtime()));
                }
                return new FsMessages.ListResponse(entries);
            });
        });
        router.file(FsMethods.STAT, request -> {
            CgPath path = allowed(request.path(), WorkspaceOperation.READ);
            return FileTask.of(() -> trusted.stat(actor, path))
                    .map(entry -> new FsMessages.StatResponse(entry.etag(), entry.isDirectory(), entry.size(),
                            entry.mtime(), false));
        });
        router.file(FsMethods.READ, request -> {
            CgPath path = allowed(request.path(), WorkspaceOperation.READ);
            return FileTask.of(() -> {
                        CgFileEntry entry = trusted.stat(actor, path);
                        boolean unchanged = !request.ifNoneMatch().isEmpty()
                                && request.ifNoneMatch().equals(entry.etag());
                        byte[] content = unchanged || entry.size() > INLINE_LIMIT
                                ? null : trusted.read(actor, path).content();
                        return new Read(entry, unchanged, content);
                    })
                    .map(read -> answerRead(path, read));
        });
        router.file(FsMethods.READ_CHUNK, request -> {
            Transfer transfer = transfers.get(request.transfer());
            if (transfer == null) {
                throw new CgFileSystemException(CgFileError.FILE_NOT_FOUND,
                        "no such transfer: " + request.transfer());
            }
            service.authorise(actor, transfer.path(), WorkspaceOperation.READ);
            int length = Math.min(request.length() <= 0 ? CHUNK_BYTES : request.length(), CHUNK_BYTES);
            return FileTask.of(() -> {
                        // A FILE SAVED MID-TRANSFER WOULD ARRIVE AS A MIX OF BOTH
                        if (!trusted.stat(actor, transfer.path()).etag().equals(transfer.etag())) {
                            throw new CgFileSystemException(CgFileError.UNKNOWN,
                                    transfer.path() + " changed while it was being read");
                        }
                        return trusted.readRange(actor, transfer.path(), request.offset(), length);
                    })
                    .map(window -> {
                        boolean eof = request.offset() + window.length >= transfer.size();
                        if (eof) transfers.remove(request.transfer());
                        return new FsMessages.ChunkResponse(window, eof);
                    });
        });
    }

    private FsMessages.ReadResponse answerRead(CgPath path, Read read) {
        CgFileEntry entry = read.entry();
        if (read.unchanged()) return new FsMessages.ReadResponse(entry.etag(), new byte[0], true, "", entry.size());
        hub.watch(peer, actor, path, false);
        service.presence().opened(actor, path);
        if (read.content() != null) {
            return new FsMessages.ReadResponse(entry.etag(), read.content(), false, "", entry.size());
        }
        // An abandoned download is dropped for the newest ones, not held until the connection closes
        while (transfers.size() >= MAX_TRANSFERS) transfers.remove(transfers.keySet().iterator().next());
        String id = "t-" + transferIds.incrementAndGet();
        transfers.put(id, new Transfer(path, entry.etag(), entry.size()));
        return new FsMessages.ReadResponse(entry.etag(), new byte[0], false, id, entry.size());
    }

    private void installChanging(FsRouter<T> router, WorkspaceService trusted) {
        router.file(FsMethods.WRITE, request -> {
            CgPath path = allowed(request.path(), WorkspaceOperation.WRITE);
            return change(request.op(), () -> FileTask.of(() -> request.create()
                            ? trusted.create(actor, path, request.content())
                            : trusted.write(actor, path, request.content(),
                                    request.etag().isEmpty() ? null : request.etag()))
                    .then(etag -> {
                        hub.noteChanged(path, request.create()
                                ? FsMessages.ChangeKind.CREATED : FsMessages.ChangeKind.MODIFIED,
                                etag, actor.displayName(), peer);
                        service.presence().setEditing(actor, path, false);
                        touched(path);
                        audit.record(actor, WorkspaceOperation.WRITE, path);
                    }));
        });
        router.file(FsMethods.CREATE, request -> {
            CgPath path = allowed(request.path(), WorkspaceOperation.WRITE);
            return change(request.op(), () -> {
                requireValidName(path);
                return FileTask.of(() -> trusted.create(actor, path, request.content()))
                        .then(etag -> {
                            hub.noteChanged(path, FsMessages.ChangeKind.CREATED, etag, actor.displayName(), peer);
                            touched(path);
                            audit.record(actor, WorkspaceOperation.WRITE, path);
                        });
            });
        });
        router.file(FsMethods.MKDIR, request -> {
            CgPath path = allowed(request.path(), WorkspaceOperation.WRITE);
            return change(request.op(), () -> {
                requireValidName(path);
                return FileTask.of(() -> {
                            trusted.mkdir(actor, path);
                            return "";
                        })
                        .then(done -> {
                            touched(path);
                            audit.record(actor, WorkspaceOperation.WRITE, path);
                        });
            });
        });
        router.file(FsMethods.DELETE, request -> {
            CgPath path = allowed(request.path(), WorkspaceOperation.WRITE);
            return change(request.op(), () -> {
                // Before the file goes: the hub records what it looked like
                hub.noteDeleted(path, actor.displayName(), peer);
                return FileTask.of(() -> trusted.deleteToTrash(actor, path, true, null))
                        .then(trashId -> {
                            service.presence().closed(actor, path);
                            touched(path);
                            audit.record(actor, WorkspaceOperation.WRITE, path);
                        });
            });
        });
        router.file(FsMethods.RENAME, request -> {
            CgPath from = allowed(request.from(), WorkspaceOperation.WRITE);
            CgPath to = allowed(request.to(), WorkspaceOperation.WRITE);
            return change(request.op(), () -> {
                requireValidName(to);
                return FileTask.of(() -> {
                            trusted.rename(actor, from, to, request.overwrite());
                            return trusted.stat(actor, to).etag();
                        })
                        .then(etag -> {
                            hub.noteRenamed(from, to, etag, actor.displayName(), peer);
                            touched(from);
                            touched(to);
                            audit.record(actor, WorkspaceOperation.WRITE, to);
                        });
            });
        });
        router.file(FsMethods.COPY, request -> {
            CgPath from = allowed(request.from(), WorkspaceOperation.READ);
            CgPath to = allowed(request.to(), WorkspaceOperation.WRITE);
            return change(request.op(), () -> {
                requireValidName(to);
                return FileTask.of(() -> {
                            trusted.copy(actor, from, to, request.overwrite());
                            return trusted.stat(actor, to).etag();
                        })
                        .then(etag -> {
                            hub.noteChanged(to, FsMessages.ChangeKind.CREATED, etag, actor.displayName(), peer);
                            touched(to);
                            audit.record(actor, WorkspaceOperation.WRITE, to);
                        });
            });
        });
    }

    private void installTrash(FsRouter<T> router, WorkspaceService trusted) {
        router.file(FsMethods.TRASH_LIST, request -> {
            String project = CgPath.parse(request.path()).project();
            service.authorise(actor, CgPath.ofProject(project), WorkspaceOperation.READ);
            return FileTask.of(() -> {
                List<FsMessages.TrashEntry> out = new ArrayList<>();
                for (WorkspaceTrash.Entry entry : trusted.trashList(actor, project)) {
                    out.add(new FsMessages.TrashEntry(entry.id(), entry.originalPath().toString(),
                            entry.actor(), entry.deletedAt(), entry.directory(), entry.size()));
                }
                return new FsMessages.TrashListResponse(out);
            });
        });
        // A trash id says nothing about its project: it is looked up first, and permission checked against that
        router.file(FsMethods.RESTORE, request -> change(request.op(),
                () -> FileTask.of(() -> trusted.trashPathOf(request.path()))
                        .next(target -> {
                            service.authorise(actor, target, WorkspaceOperation.WRITE);
                            return FileTask.of(() -> trusted.restore(actor, request.path()));
                        })
                        .then(restored -> {
                            hub.noteChanged(restored, FsMessages.ChangeKind.CREATED, null,
                                    actor.displayName(), peer);
                            touched(restored);
                            audit.record(actor, WorkspaceOperation.WRITE, restored);
                        })
                        .map(CgPath::toString)));
        router.file(FsMethods.PURGE, request -> change(request.op(),
                () -> FileTask.of(() -> trusted.trashPathOf(request.path()))
                        .next(target -> {
                            service.authorise(actor, target, WorkspaceOperation.WRITE);
                            return FileTask.of(() -> {
                                if (!trusted.purge(actor, request.path())) {
                                    throw new CgFileSystemException(CgFileError.FILE_NOT_FOUND,
                                            "no such trash entry: " + request.path());
                                }
                                return request.path();
                            });
                        })
                        .then(purged -> audit.record(actor, WorkspaceOperation.WRITE, null))));
    }

    private void installWatching(FsRouter<T> router, WorkspaceService trusted) {
        router.file(FsMethods.WATCH, request -> {
            CgPath path = allowed(request.path(), WorkspaceOperation.READ);
            return FileTask.of(() -> trusted.stat(actor, path))
                    .map(entry -> {
                        hub.watch(peer, actor, path, "recursive".equals(request.op()));
                        service.presence().opened(actor, path);
                        return new FsMessages.EtagResponse("");
                    });
        });
        router.answer(FsMethods.UNWATCH, request -> {
            CgPath path = CgPath.parse(request.path());
            hub.unwatch(peer, path);
            service.presence().closed(actor, path);
            return new FsMessages.EtagResponse("");
        });
        router.file(FsMethods.EDITING, request -> {
            CgPath path = allowed(request.path(), WorkspaceOperation.READ);
            return FileTask.of(() -> trusted.stat(actor, path))
                    .map(entry -> {
                        service.presence().setEditing(actor, path, "dirty".equals(request.op()));
                        return new FsMessages.EtagResponse("");
                    });
        });
    }

    /** {@code path}, parsed, if this actor may do that to it. */
    private CgPath allowed(String path, WorkspaceOperation operation) {
        CgPath parsed = CgPath.parse(path);
        service.authorise(actor, parsed, operation);
        return parsed;
    }

    /**
     * A change: rate limited, and answered from what it answered before if the client sends the same {@code op}
     * again.
     */
    private FileTask<FsMessages.EtagResponse> change(String op, Supplier<FileTask<String>> work) {
        if (!audit.allow(actor)) {
            audit.refused(actor, WorkspaceOperation.WRITE, null, "rate limit");
            throw new FsRefusal(FsError.RATE_LIMITED, "too many changes; slow down");
        }
        String repeat = operations.answerFor(op);
        if (repeat != null) return FileTask.done(new FsMessages.EtagResponse(repeat));
        return work.get()
                .then(answer -> operations.record(op, answer))
                .map(FsMessages.EtagResponse::new);
    }

    /**
     * What this peer should be told about who else is here — or <b>null when it already knows</b>.
     *
     * <p>Scoped to the paths <em>this</em> actor has open, which is the only scope that is both useful
     * and safe: a peer hears about a file the moment somebody else opens one it is holding, and hears
     * nothing about files it never asked for. Telling everyone about everything would leak which files
     * exist to somebody who never asked — the rule the change fan-out already follows.</p>
     *
     * <p>Two gates, and both are needed. The version counter makes the common tick free. The equality
     * check makes it <b>exact</b>: presence is global, so anybody's change bumps the version for
     * everybody, and without it every peer would be re-sent its own unchanged picture on every one of
     * somebody else's keystroke-driven transitions.</p>
     */
    @Nullable
    public FsMessages.PresenceNotification presenceFor() {
        int version = service.presence().version();
        if (version == lastPresenceVersion) return null;
        lastPresenceVersion = version;

        List<FsMessages.PresenceEntry> entries = new ArrayList<>();
        for (CgPath path : service.presence().pathsOpenBy(actor)) {
            List<String> editing = service.presence().whoElseIsEditing(actor, path);
            // OTHERS ONLY. The client's map is "who else", so filtering here is what makes its own
            // accessor mean what it is named -- and a peer listing itself would show you your own name
            // as somebody to worry about.
            for (String who : service.presence().whoElseHasOpen(actor, path)) {
                entries.add(new FsMessages.PresenceEntry(path.toString(), who, editing.contains(who)));
            }
        }
        if (entries.equals(lastPresence)) return null;
        lastPresence = entries;
        return new FsMessages.PresenceNotification(entries);
    }

    /** @see #presenceFor */
    private int lastPresenceVersion = -1;

    /** @see #presenceFor */
    @Nullable
    private List<FsMessages.PresenceEntry> lastPresence;

    /** What this peer may do, per project. A HINT — the server re-checks every operation regardless. */
    public FsMessages.CapabilitiesNotification capabilities() {
        List<FsMessages.ProjectCapability> out = new ArrayList<>();
        for (WorkspaceService.ProjectCapability capability : service.capabilities(actor)) {
            // THE SCRIPTING MODE TRAVELS WITH THE OTHER TWO, because it is the same kind of statement
            // and arrives at the same moment: what this actor may do with this project. Dropping it
            // here is exactly the shape that makes a capability look enforced and be advisory.
            out.add(new FsMessages.ProjectCapability(capability.project(),
                    capability.mayRead(), capability.mayWrite(), capability.scripting()));
        }
        return new FsMessages.CapabilitiesNotification(out);
    }

    /** The greeting: this server's version and its own facts. @see FsHello */
    public FsHello hello() {
        boolean caseSensitive = service.caseSensitive();
        return new FsHello(FsHello.VERSION, caseSensitive, FsHello.WINDOWS_RESERVED, 255,
                FsHello.DEFAULT_SERVICES_TIER, FsHello.DEFAULT_READ_ONLY_TIER,
                WorkspaceService.MAX_FILE_BYTES, service.workspaceId(), actor.displayName());
    }

    /** This peer's editing flag, set from what the client reports about its own document. */
    public void setEditing(CgPath path, boolean dirty) {
        service.presence().setEditing(actor, path, dirty);
    }

    /** What this peer should be told about, this tick. Empty when there is nothing. */
    public List<FsMessages.FileChange> changesFor(Map<Object, List<FsMessages.FileChange>> byPeer) {
        List<FsMessages.FileChange> mine = byPeer.get(peer);
        return mine == null ? List.of() : mine;
    }

    /** Everything this peer had open goes when the connection does. */
    public void close() {
        hub.forget(peer);
        service.presence().left(actor);
        transfers.clear();
    }

    // ── Plumbing ────────────────────────────────────────────────────────────────────────────────

    /** Where a handler is registered. The connection's {@code onRequest}, in production. */
    public interface Registrar<T> {
        void register(String method, CgCall.Handler<T> handler);
    }

    /**
     * Refuses a name the host itself would refuse — <b>before</b> the round trip has any effect.
     *
     * <p>The client asks the same question from {@link FsHello} when the dialog is open, so a person
     * sees the refusal as they type. This is the authority: a client is a hint and never a gate.</p>
     */
    private void requireValidName(CgPath path) {
        String name = path.name();
        if (name != null && !name.isEmpty() && !hello().isValidName(name)) {
            audit.refused(actor, WorkspaceOperation.WRITE, path, "invalid name");
            throw new CgFileSystemException(CgFileError.INVALID_PATH,
                    "'" + name + "' is not a name this host will accept");
        }
    }
}
