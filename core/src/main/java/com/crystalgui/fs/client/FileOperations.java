package com.crystalgui.fs.client;

import com.crystalgui.fs.ContentHash;
import com.crystalgui.fs.CgFileError;
import com.crystalgraphics.job.reply.CgPendingReply;
import com.crystalgraphics.job.reply.CgPendingStream;
import com.crystalgraphics.job.reply.CgReply;
import com.crystalgraphics.job.reply.CgReplyError;
import com.crystalgraphics.job.reply.CgStream;
import com.crystalgui.core.signal.Signal;
import com.crystalgui.core.undo.Edit;
import com.crystalgui.core.undo.UndoStack;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.protocol.FsError;
import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.fs.protocol.FsMethod;
import com.crystalgui.fs.protocol.FsMethods;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import org.jetbrains.annotations.Nullable;

/**
 * Reading and writing files — every answer a {@link CgReply}, every partial answer a {@link CgStream}.
 *
 * <pre>{@code
 * files.readWhole(resource).then(content -> …).onError(error -> …);
 * files.write(resource, bytes, etag).then(newEtag -> …);
 * files.batch("move files", batch -> batch.rename(from, to, false)).then(result -> …);
 * }</pre>
 *
 * <p>Reached through {@link WorkspaceClient#files()}. Every mutation carries an operation id, so a call
 * retried after a timeout is answered rather than performed twice, and announces itself through
 * {@link #onWillRun}, {@link #onDidRun} and {@link #onDidFail} — which is where an undo stack, an audit
 * view and a file tree all listen rather than each call site reporting for itself.</p>
 *
 * <h3>Operations are serialised per resource</h3>
 *
 * <p>VS Code's {@code ResourceQueue}. A save and a reload of one file must never interleave, and
 * nothing about the wire orders them: the multiplexer round-robins streams, so two calls about one file
 * arrive in whichever order their windows opened. The queue is per resource rather than global, so a
 * save of one file does not wait behind a listing of another.</p>
 */
public final class FileOperations {

    private final FsCall<?> calls;
    private final AtomicLong operationIds = new AtomicLong();

    /** Per resource, the tail of the chain. @see #after */
    private final Map<Resource, CgReply<?>> queues = new LinkedHashMap<>();

    /** A mutation is about to run. What an undo stack and an audit view both listen to. */
    public final Signal.Value<Resource> onWillRun = new Signal.Value<>();

    /** It succeeded. */
    public final Signal.Value<Resource> onDidRun = new Signal.Value<>();

    /**
     * It did not, and why.
     *
     * <p>A {@code CgReplyError} rather than an {@code FsError}, because not every failure is the
     * filesystem's: a cancelled operation settles with {@code CANCELLED}, and a caller branching on
     * {@code code()} handles both without knowing which layer raised it. {@code FsError} is what a
     * filesystem failure actually carries, and it is a {@code CgReplyError}.</p>
     */
    public final Signal.Pair<Resource, CgReplyError> onDidFail =
            new Signal.Pair<>();

    /**
     * The workspace's own undo history — creates, moves and deletes.
     *
     * <p>Not a document's: an {@code UndoStack} belongs to whatever it undoes, and a file operation
     * changes the workspace rather than any one file's contents. The explorer is the scope this is
     * reached through, so Ctrl+Z there takes back a rename while Ctrl+Z in an editor still reaches the
     * editor's own.</p>
     */
    private final UndoStack undoStack = new UndoStack();

    /** Told of this client's own saves and creates, so other applications here hear of them at once. */
    private final Echo echo;

    @FunctionalInterface
    interface Echo {
        void announce(Resource resource, FsMessages.ChangeKind kind, String etag);
    }

    /** A change this client shows before the server has answered. */
    @FunctionalInterface
    interface Expectation {
        Expectation NONE = done -> { };

        /** @param done false where the server refused: what was shown is taken back */
        void settled(boolean done);
    }

    /** What this client already holds, which a read is answered from and a write updates. */
    interface Local {
        /** A file or folder about to be made. */
        default Expectation creating(Resource resource, boolean directory, byte[] content) {
            return Expectation.NONE;
        }

        /** A file or folder about to go, with everything in it. */
        default Expectation removing(Resource resource) {
            return Expectation.NONE;
        }

        /** A file or folder about to be moved, or copied where {@code keep}. */
        default Expectation moving(Resource from, Resource to, boolean keep) {
            return Expectation.NONE;
        }

        @Nullable
        Content cached(Resource resource);

        void arrived(String version, byte[] content);

        /** A write is on its way; the answer runs when it has settled. */
        Runnable writing(Resource resource);

        void written(Resource resource, String version, byte[] content);

        Local NONE = new Local() {
            @Override
            @Nullable
            public Content cached(Resource resource) {
                return null;
            }

            @Override
            public void arrived(String version, byte[] content) {
            }

            @Override
            public Runnable writing(Resource resource) {
                return () -> { };
            }

            @Override
            public void written(Resource resource, String version, byte[] content) {
            }
        };
    }

    private final Local local;

    FileOperations(FsCall<?> calls, Echo echo) {
        this(calls, echo, Local.NONE);
    }

    FileOperations(FsCall<?> calls, Echo echo, Local local) {
        this.local = local;
        this.calls = calls;
        this.echo = echo;
    }

    public UndoStack undoStack() {
        return undoStack;
    }

    /**
     * Records an operation so Ctrl+Z in the explorer can take it back.
     *
     * <p>Both halves only <b>issue</b> a call; neither waits for one. The operation is already
     * asynchronous and an {@link Edit} that blocked would block the frame — so a view updates when the
     * answer arrives, through the same {@link #onDidRun} every other change takes. Undo is not a second
     * way for a tree to learn about a change.</p>
     */
    private void record(String label, Runnable redo, Runnable undo) {
        if (isReplay()) return;
        undoStack.push(new FileEdit(label, redo, undo));
    }

    /**
     * Whether this call is the stack replaying a step rather than somebody making one.
     *
     * <p>Undo issues the inverse operation and redo issues the original, both through these same
     * methods — so without this each replay would push another entry and the stack would grow on every
     * Ctrl+Z.</p>
     *
     * <p><b>Asked when the call is issued, never when it settles.</b> A delete records its step from the
     * answer, because the trash id it needs arrives with it — and by then the stack has finished
     * applying and would say no. So the answer is taken up front and carried.</p>
     */
    private boolean isReplay() {
        return undoStack.isApplying();
    }

    /** @see #record */
    private static final class FileEdit implements Edit {

        private final String label;
        private final Runnable redo;
        private final Runnable undo;

        // A class rather than a record: a record's component accessors would be named apply() and
        // undo(), which collide with Edit's own methods.
        FileEdit(String label, Runnable redo, Runnable undo) {
            this.label = label;
            this.redo = redo;
            this.undo = undo;
        }

        @Override
        public void apply() {
            redo.run();
        }

        @Override
        public void undo() {
            undo.run();
        }

        @Override
        public String label() {
            return label;
        }
    }

    // ── Reading ─────────────────────────────────────────────────────────────────────────────────

    /**
     * The server's <b>answer</b> to a read — which may be the bytes, and may be a transfer to pull.
     *
     * <p><b>Named for the shape, because taking {@code content()} from it is a data-loss bug.</b> The
     * server decides inline-or-transfer against its own limit, so a caller that reads the field and
     * stops is correct for every small file and silently wrong for a large one: it gets an empty array
     * and no error. That shipped five times over — a reload, a copy, a drop-copy, a merge and the
     * project index — each written by somebody who reasonably believed a method called {@code read}
     * returned what a file holds. {@link #readWhole} is that method; this one is for a caller that
     * wants the shape (a conditional read's {@code unchanged}, an etag, a size, a probe).</p>
     *
     * <p>Coalesced: a second read of one resource while the first is in flight is the same reply.</p>
     */
    public CgReply<FsMessages.ReadResponse> readResponse(Resource resource) {
        return readResponse(resource, null);
    }

    /**
     * The same, conditional on an etag the caller already holds.
     *
     * <p>The server answers "unchanged" and sends no bytes when it matches, which is what makes
     * reopening a tab cost one small message. HTTP's {@code If-None-Match}, which the read path already
     * spoke and which nothing above it could reach.</p>
     */
    public CgReply<FsMessages.ReadResponse> readResponse(Resource resource,
                                                       @Nullable String ifNoneMatch) {
        return calls.coalesced("read:" + resource + ":" + (ifNoneMatch == null ? "" : ifNoneMatch),
                FsMethods.READ, new FsMessages.ReadRequest(resource.toString(),
                        ifNoneMatch == null ? "" : ifNoneMatch));
    }

    /**
     * A file's bytes, <b>pipelined</b> — the chunks arrive as they land and the whole is the result.
     *
     * <p>A file above the inline limit is answered as a transfer, and this pulls it through: each chunk
     * reaches {@link CgStream#onPartial} as it lands, and the whole sequence is the settled value. Use it
     * when there is something to do with a partial answer — a progress bar, a partial parse — and
     * {@link #read} otherwise.</p>
     */
    public CgStream<byte[]> readStream(Resource resource) {
        CgPendingStream<byte[]> stream = new CgPendingStream<>(null);
        readResponse(resource).onError(stream::fail).then(response -> emitFrom(stream, response));
        return stream;
    }

    /** Inline content is one chunk; a transfer is pulled. The one place that branch is written. */
    private void emitFrom(CgPendingStream<byte[]> stream, FsMessages.ReadResponse response) {
        if (response.transfer().isEmpty()) {
            stream.emit(response.content());
            stream.finish();
            return;
        }
        new Pull(stream, response.transfer(), response.size()).more();
    }

    /** How much of a transfer is asked for at a time; the server may answer with less. */
    private static final int PIECE_BYTES = 64 * 1024;
    /**
     * How many pieces are on their way at once, at first and at most: one at a time costs a big file a round trip for
     * each. Doubled every time as many as that have landed, as TCP's slow start is.
     */
    private static final int FIRST_AHEAD = 64, MOST_AHEAD = 256;

    /** One transfer being read: pieces are asked for ahead, and handed on in order whatever order they land in. */
    private final class Pull {

        private final CgPendingStream<byte[]> stream;
        private final String transfer;
        private final long size;
        private final Map<Long, byte[]> early = new HashMap<>();
        private long asked, handedOn;
        private long ahead = (long) FIRST_AHEAD * PIECE_BYTES, doubleAt = ahead;
        private boolean over;

        Pull(CgPendingStream<byte[]> stream, String transfer, long size) {
            this.stream = stream;
            this.transfer = transfer;
            this.size = size;
        }

        void more() {
            while (!over && asked < size && asked - handedOn < ahead) {
                long offset = asked;
                int length = (int) Math.min(PIECE_BYTES, size - offset);
                asked += length;
                ask(offset, length);
            }
        }

        private void ask(long offset, int length) {
            calls.send(FsMethods.READ_CHUNK, new FsMessages.ChunkRequest(transfer, offset, length))
                    .onError(this::fail)
                    .then(chunk -> landed(offset, length, chunk.content()));
        }

        private void landed(long offset, int length, byte[] piece) {
            if (over) return;
            if (piece.length == 0) {
                fail(FsError.of(FsError.FAILED, "the file got shorter while it was read"));
                return;
            }
            early.put(offset, piece);
            if (piece.length < length) ask(offset + piece.length, length - piece.length);
            for (byte[] next = early.remove(handedOn); next != null; next = early.remove(handedOn)) {
                handedOn += next.length;
                stream.emit(next);
            }
            if (handedOn >= doubleAt && ahead < (long) MOST_AHEAD * PIECE_BYTES) {
                ahead *= 2;
                doubleAt = handedOn + ahead;
            }
            if (handedOn < size) {
                more();
                return;
            }
            over = true;
            stream.finish();
        }

        private void fail(CgReplyError why) {
            if (over) return;
            over = true;
            stream.fail(why);
        }
    }

    /**
     * <b>Every byte of a file, however it arrives</b> — the method to reach for.
     *
     * <p>Inline or transfer, joined here, with the etag those bytes were read at. Both of those are
     * what a caller actually wants: the etag is what a later write quotes back, so answering it here
     * is what lets a document open in <em>one</em> round trip rather than a read and a {@code stat}
     * beside it.</p>
     *
     * <p><b>Coalesced by resource</b>, which is a correctness property and not only a saving: a
     * transfer id is answered once and destroyed by the server when a pull reaches EOF, so two readers
     * sharing one coalesced {@link #readResponse} would pull the same id and whichever finished first
     * would take it out from under the other. Two panes restoring one large file is exactly that.</p>
     */
    public CgReply<Content> readWhole(Resource resource) {
        CgReply<Content> inFlight = wholeReads.get(resource);
        if (inFlight != null && !inFlight.isDone()) return inFlight;

        CgPendingReply<Content> done = new CgPendingReply<>(null);
        wholeReads.put(resource, done);
        done.always(() -> wholeReads.remove(resource, done));
        fetch(resource, done, true);
        return done;
    }

    private void fetch(Resource resource, CgPendingReply<Content> done, boolean mayRetry) {
        // Asked even when the bytes are held: the server answers "unchanged" and sends none
        Content known = local.cached(resource);
        readResponse(resource, known == null ? null : known.etag())
                .onError(done::fail)
                .then(response -> {
                    if (response.unchanged() && known != null) {
                        done.resolve(known);
                        return;
                    }
                    CgPendingStream<byte[]> chunks = new CgPendingStream<>(null);
                    chunks.onError(done::fail)
                            .then(pieces -> {
                                byte[] whole = join(pieces);
                                // A save landing between two pieces leaves a mix of both
                                if (!ContentHash.of(whole).equals(response.etag())) {
                                    if (mayRetry) fetch(resource, done, false);
                                    else done.fail(new CgReplyError(CgFileError.UNKNOWN.name(),
                                            resource + " kept changing while it was being read"));
                                    return;
                                }
                                local.arrived(response.etag(), whole);
                                done.resolve(new Content(whole, response.etag()));
                            });
                    emitFrom(chunks, response);
                });
    }

    /** What a file holds, and the etag it held it at. @see #readWhole */
    public record Content(byte[] bytes, String etag) {
    }

    /** Per resource, the whole-file read in flight. @see #readWhole */
    private final Map<Resource, CgReply<Content>> wholeReads = new LinkedHashMap<>();

    /** The chunks, in order, as one array. */
    private static byte[] join(List<byte[]> chunks) {
        if (chunks.size() == 1) return chunks.get(0);
        int total = 0;
        for (byte[] chunk : chunks) total += chunk.length;
        byte[] whole = new byte[total];
        int at = 0;
        for (byte[] chunk : chunks) {
            System.arraycopy(chunk, 0, whole, at, chunk.length);
            at += chunk.length;
        }
        return whole;
    }

    /** A file's metadata, with the etag a write must quote back. */
    public CgReply<FsMessages.StatResponse> stat(Resource resource) {
        return calls.coalesced("stat:" + resource, FsMethods.STAT, new FsMessages.PathRequest(resource.toString()));
    }

    /** Every project this actor may see. */
    public CgReply<FsMessages.ProjectsResponse> projects() {
        return calls.coalesced("projects", FsMethods.PROJECTS, new FsMessages.PathRequest(""));
    }

    /** Makes a project. Not undoable: taking one back would delete a folder. */
    public CgReply<FsMessages.ProjectEntry> openFolder(String folder) {
        return calls.send(FsMethods.OPEN_FOLDER, new FsMessages.PathRequest(folder));
    }

    public CgReply<FsMessages.ProjectEntry> createProject(FsMessages.CreateProjectRequest request) {
        return calls.send(FsMethods.CREATE_PROJECT, request);
    }

    public CgReply<FsMessages.ProjectEntry> renameProject(String id, String name) {
        return calls.send(FsMethods.RENAME_PROJECT, new FsMessages.MoveRequest(id, name, false, ""));
    }

    public CgReply<FsMessages.EtagResponse> deleteProject(String id) {
        return calls.send(FsMethods.DELETE_PROJECT, new FsMessages.PathRequest(id));
    }

    // ── Writing ─────────────────────────────────────────────────────────────────────────────────

    /**
     * Replaces a file, refusing if it moved since {@code etag}.
     *
     * <p>An unconditional overwrite passes null, which is the deliberate "mine wins" a person chooses
     * in a conflict dialog — never a default.</p>
     */
    public CgReply<String> write(Resource resource, byte[] content, @Nullable String etag) {
        Runnable settled = local.writing(resource);
        return mutate(resource, FsMethods.WRITE, op -> new FsMessages.WriteRequest(resource.toString(),
                        inline(content), etag == null ? "" : etag, false, true, op, uploadName(op, content)),
                FsMessages.ChangeKind.MODIFIED, content)
                .then(written -> local.written(resource, written, content))
                .always(settled);
    }

    /** Creates a file that must not already exist. */
    public CgReply<String> create(Resource resource, byte[] content) {
        Expectation shown = local.creating(resource, false, content);
        CgReply<String> created = settling(shown, mutate(resource, FsMethods.CREATE, op -> new FsMessages.WriteRequest(
                        resource.toString(), inline(content), "", true, false, op, uploadName(op, content)),
                FsMessages.ChangeKind.CREATED, content));
        record("create " + resource.name(),
                () -> create(resource, content),
                () -> delete(resource));
        return created;
    }

    public CgReply<String> mkdir(Resource resource) {
        Expectation shown = local.creating(resource, true, new byte[0]);
        CgReply<String> made = settling(shown,
                mutate(resource, FsMethods.MKDIR, op -> new FsMessages.PathRequest(resource.toString(), op)));
        record("create " + resource.name(),
                () -> mkdir(resource),
                () -> delete(resource));
        return made;
    }

    /**
     * Moves a file to the trash, answering the id that can restore it.
     *
     * <p><b>The trash id is what makes a delete undoable</b>, and it arrives with the answer rather than
     * before it — so the undo entry is recorded when the delete succeeds, not when it is issued. A
     * delete the server refuses leaves nothing on the stack, which is right: Ctrl+Z must not offer to
     * take back something that never happened.</p>
     */
    public CgReply<String> delete(Resource resource) {
        boolean replay = isReplay();
        Expectation shown = local.removing(resource);
        return settling(shown, mutate(resource, FsMethods.DELETE, op -> new FsMessages.PathRequest(resource.toString(), op)))
                .then(trashId -> {
                    // NO TRASH, NO UNDO. A host without one deletes for good, and offering to take it
                    // back would be a promise nothing can keep.
                    if (replay || trashId == null || trashId.isEmpty()) return;
                    undoStack.push(new FileEdit("delete " + resource.name(),
                            () -> delete(resource),
                            () -> restore(trashId)));
                });
    }

    /** Puts back what a delete moved to the trash. */
    public CgReply<String> restore(String trashId) {
        return calls.send(FsMethods.RESTORE, new FsMessages.PathRequest(trashId))
                .map(FsMessages.EtagResponse::etag);
    }

    public CgReply<String> rename(Resource from, Resource to, boolean overwrite) {
        Expectation shown = local.moving(from, to, false);
        CgReply<String> moved = settling(shown, mutate(from, FsMethods.RENAME,
                op -> new FsMessages.MoveRequest(from.toString(), to.toString(), overwrite, op)));
        // NEVER OVERWRITING ON THE WAY BACK, whatever the original did: undoing a move that replaced
        // something must not replace whatever is at the source now.
        record("move " + from.name(),
                () -> rename(from, to, overwrite),
                () -> rename(to, from, false));
        return moved;
    }

    /**
     * Runs a mutation: queued behind anything else about this resource, announced, and carrying an
     * operation id so a retry after a timeout is answered rather than performed again.
     */
    /** Content above this goes up in pieces ahead of its write. */
    private static final int LARGEST_MESSAGE = 256 * 1024;

    /** Pieces in flight at once, so each one's timeout covers only its own journey. */
    private static final int UPLOAD_WINDOW = 8;

    private static byte[] inline(byte[] content) {
        return content.length <= LARGEST_MESSAGE ? content : new byte[0];
    }

    private static String uploadName(String op, byte[] content) {
        return content.length <= LARGEST_MESSAGE ? "" : op;
    }

    /** Sends the pieces of one large write, then runs it. */
    private final class Upload {
        private final String op;
        private final byte[] content;
        private final Runnable arrived;
        private final Consumer<CgReplyError> failed;
        private int next;
        private int inFlight;
        private boolean over;

        Upload(String op, byte[] content, Runnable arrived, Consumer<CgReplyError> failed) {
            this.op = op;
            this.content = content;
            this.arrived = arrived;
            this.failed = failed;
        }

        void fill() {
            while (!over && inFlight < UPLOAD_WINDOW && next < content.length) {
                int at = next;
                next = Math.min(content.length, at + PIECE_BYTES);
                inFlight++;
                calls.send(FsMethods.UPLOAD, new FsMessages.UploadChunk(op, at, Arrays.copyOfRange(content, at, next)))
                        .then(answer -> {
                            inFlight--;
                            if (over) return;
                            if (next == content.length && inFlight == 0) {
                                over = true;
                                arrived.run();
                            } else {
                                fill();
                            }
                        })
                        .onError(error -> {
                            if (over) return;
                            over = true;
                            failed.accept(error);
                        });
            }
        }
    }

    private <A> CgReply<String> mutate(Resource resource, FsMethod<A, FsMessages.EtagResponse> method,
                                     Function<String, A> args) {
        return mutate(resource, method, args, null, null);
    }

    private <A> CgReply<String> mutate(Resource resource, FsMethod<A, FsMessages.EtagResponse> method,
                                     Function<String, A> args, @Nullable FsMessages.ChangeKind announce,
                                     @Nullable byte[] content) {
        String op = "op-" + operationIds.incrementAndGet();
        return after(resource, () -> {
            onWillRun.emit(resource);
            CgPendingReply<FsMessages.EtagResponse> answer = new CgPendingReply<>(null);
            Runnable send = () -> calls.send(method, args.apply(op)).then(answer::resolve).onError(answer::fail);
            if (content == null || content.length <= LARGEST_MESSAGE) send.run();
            else new Upload(op, content, send, answer::fail).fill();
            return answer
                    .map(FsMessages.EtagResponse::etag)
                    .then(etag -> {
                        onDidRun.emit(resource);
                        if (announce != null) echo.announce(resource, announce, etag);
                    })
                    .onError(error -> onDidFail.emit(resource, error));
        });
    }

    private static <R> CgReply<R> settling(Expectation shown, CgReply<R> reply) {
        return reply.then(done -> shown.settled(true)).onError(error -> shown.settled(false));
    }

    /**
     * Chains work behind whatever else is outstanding for this resource.
     *
     * <p>The queue is the reply itself: each operation's completion is what starts the next. A resource
     * with nothing outstanding starts immediately, so the ordinary case pays one map lookup.</p>
     */
    private <R> CgReply<R> after(Resource resource, Supplier<CgReply<R>> work) {
        CgReply<?> previous = queues.get(resource);
        if (previous == null || previous.isDone()) {
            CgReply<R> started = work.get();
            queues.put(resource, started);
            started.always(() -> queues.remove(resource, started));
            return started;
        }
        CgPendingReply<R> chained =
                new CgPendingReply<>(null);
        queues.put(resource, chained);
        previous.always(() -> work.get()
                .then(chained::resolve)
                .onError(chained::fail));
        chained.always(() -> queues.remove(resource, chained));
        return chained;
    }

    /**
     * Copies a file or a directory — <b>on the server</b>.
     *
     * <p>It was a read and a create here, which meant a 40 MB file made a 40 MB round trip in each
     * direction to end up beside itself, and a FOLDER could not be copied at all: a read of one is an
     * error, so the explorer's copy-drop silently did nothing for every directory dropped on it. The
     * bytes are already where they are going; only the instruction has to travel.</p>
     *
     * <p>Queued behind the <b>source</b>, as a rename is: what a copy is exposed to is a pending write
     * to the thing it is copying, and a destination that does not exist yet has nothing outstanding.</p>
     */
    public CgReply<String> copy(Resource from, Resource to, boolean overwrite) {
        Expectation shown = local.moving(from, to, true);
        CgReply<String> copied = settling(shown, mutate(from, FsMethods.COPY,
                op -> new FsMessages.MoveRequest(from.toString(), to.toString(), overwrite, op)));
        // A COPY'S UNDO IS A DELETE OF WHAT IT MADE, never a restore: nothing was taken away.
        record("copy " + from.name(),
                () -> copy(from, to, overwrite),
                () -> delete(to));
        return copied;
    }

    public CgReply<String> copy(Resource from, Resource to) {
        return copy(from, to, false);
    }

    /**
     * What is recoverable in a project, newest first.
     *
     * <p>The half of the trash that could not be reached. A delete answered an id and a restore
     * redeemed one, so the only recoverable deletions were those a client still held a receipt for —
     * this session's, and only until it forgot. Everything deleted before that was on the server's
     * disk, kept, and unreachable by any route.</p>
     *
     * @param inProject any resource in the project whose trash is wanted; its project is what is asked
     */
    public CgReply<List<FsMessages.TrashEntry>> trash(Resource inProject) {
        return calls.send(FsMethods.TRASH_LIST, new FsMessages.PathRequest(inProject.toString()))
                .map(FsMessages.TrashListResponse::entries);
    }

    /**
     * Destroys a trashed entry for good.
     *
     * <p><b>Not undoable, and that is the point of it</b> — the entry is the only copy left, so there is
     * nothing an undo step could put back. Everything else here records one.</p>
     */
    public CgReply<String> purge(String trashId) {
        return calls.send(FsMethods.PURGE, new FsMessages.PathRequest(trashId))
                .map(FsMessages.EtagResponse::etag);
    }

    /**
     * {@code notes.txt} → {@code notes copy.txt} → {@code notes copy 2.txt}.
     *
     * <p>VS Code's {@code findValidPasteFileTarget}. Here rather than in a widget because it is a rule
     * about naming a file in this workspace, and both the explorer's paste and its drop ask for it.</p>
     *
     * @param taken names already present in the destination folder
     */
    public static String incrementalName(String name, List<String> taken) {
        if (!taken.contains(name)) return name;
        int dot = name.lastIndexOf('.');
        // A leading dot is the whole name of a dotfile, not an extension -- ".gitignore copy", never
        // "gitignore copy.". Same rule LanguageRegistry applies when it decides a language.
        String stem = dot > 0 ? name.substring(0, dot) : name;
        String suffix = dot > 0 ? name.substring(dot) : "";
        String candidate = stem + " copy" + suffix;
        for (int n = 2; taken.contains(candidate); n++) {
            candidate = stem + " copy " + n + suffix;
        }
        return candidate;
    }

    // ── Batches ─────────────────────────────────────────────────────────────────────────────────

    /**
     * Several operations as one undo step, with failures reported per item.
     *
     * <p>The batch settles when its members do, and its result names the ones that failed: the eleven
     * files that copied stay copied and the one that did not is reported. Failing wholesale would hand
     * the caller an error and no list, so it could not say which.</p>
     */
    public CgReply<BatchResult> batch(String label, Consumer<Batch> body) {
        Batch batch = new Batch(label);
        body.accept(batch);

        CgPendingReply<BatchResult> settled =
                new CgPendingReply<>(() -> {
                    for (CgReply<?> member : batch.members) member.cancel();
                });
        // SETTLED, not SUCCEEDED. `CgReply.all` fails on the first failure, which is right for "I need all
        // of these" and wrong for a batch: the point of reporting per item is that the eleven files that
        // copied stay copied and the one that did not is NAMED. A batch that failed wholesale would hand
        // the caller an error and no list, so it could not say which one.
        int[] remaining = {batch.members.size()};
        if (remaining[0] == 0) {
            settled.resolve(batch.result());
            return settled;
        }
        for (CgReply<?> member : batch.members) {
            member.always(() -> {
                if (--remaining[0] == 0) settled.resolve(batch.result());
            });
        }
        return settled;
    }

    /** What a batch collected. */
    public record BatchResult(String label, int succeeded, List<Failure> failures) {

        public boolean isCompletelySuccessful() {
            return failures.isEmpty();
        }
    }

    public record Failure(Resource resource, CgReplyError error) {
    }

    /** The operations of one batch, gathered. */
    public final class Batch {
        private final String label;
        private final List<CgReply<?>> members = new ArrayList<>();
        private final List<Failure> failures = new ArrayList<>();
        private int succeeded;

        private Batch(String label) {
            this.label = label;
        }

        public Batch write(Resource resource, byte[] content, @Nullable String etag) {
            return track(resource, FileOperations.this.write(resource, content, etag));
        }

        public Batch create(Resource resource, byte[] content) {
            return track(resource, FileOperations.this.create(resource, content));
        }

        public Batch delete(Resource resource) {
            return track(resource, FileOperations.this.delete(resource));
        }

        public Batch rename(Resource from, Resource to, boolean overwrite) {
            return track(from, FileOperations.this.rename(from, to, overwrite));
        }

        public Batch copy(Resource from, Resource to) {
            return track(from, FileOperations.this.copy(from, to));
        }

        public Batch mkdir(Resource resource) {
            return track(resource, FileOperations.this.mkdir(resource));
        }

        private Batch track(Resource resource, CgReply<?> member) {
            members.add(member);
            member.then(ok -> succeeded++)
                    .onError(error -> failures.add(new Failure(resource, error)));
            return this;
        }

        private BatchResult result() {
            return new BatchResult(label, succeeded, List.copyOf(failures));
        }
    }
}
