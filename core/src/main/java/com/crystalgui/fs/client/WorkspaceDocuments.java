package com.crystalgui.fs.client;

import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgui.fs.protocol.FsMethods;
import com.crystalgui.document.FileDocumentModel;
import com.crystalgui.document.TextDocumentModel;
import com.crystalgui.core.async.JobScheduler;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Supplier;
import com.crystalgui.core.dispose.Disposable;
import com.crystalgui.core.signal.ConnectionGroup;
import com.crystalgraphics.job.reply.CgPendingReply;
import com.crystalgraphics.job.reply.CgReply;
import com.crystalgui.core.signal.Signal;
import com.crystalgui.document.Document;
import com.crystalgui.document.DocumentKind;
import com.crystalgui.document.DocumentKinds;
import com.crystalgui.document.DocumentReference;
import com.crystalgui.document.DocumentState;
import com.crystalgui.document.Documents;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.protocol.FsError;
import com.crystalgui.fs.protocol.FsMessages;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import org.jetbrains.annotations.Nullable;

/**
 * The open documents, and the wire underneath them.
 *
 * <pre>{@code
 * documents.open(resource).then(reference -> …);
 * documents.save(document).onError(conflict -> …);
 * documents.onDidChangeState.connect((document, state) -> …);
 * }</pre>
 *
 * <p>Built over a {@link WorkspaceClient} and a {@link DocumentKinds}: opening reads the resource through the
 * workspace, asks the kinds which model to build, and hands back a {@link DocumentReference}. A second
 * caller for one resource joins the document already open, which is what makes two split panes one
 * document.</p>
 *
 * <h3>The save is the synchronisation point</h3>
 *
 * <p>A document lives on one client between saves. A save quotes the etag it last saw and is refused
 * if the file moved; the refusal is a conflict a person resolves. So every disagreement is an etag
 * mismatch and surfaces where somebody can act on it.</p>
 *
 * <h3>What a change on the server means depends on whether the document is dirty</h3>
 *
 * <p>Clean, it reloads through {@code adopt} — no prompt, no decision, and the undo history is fenced
 * so Ctrl+Z cannot resurrect the replaced text. Dirty, it is marked {@link DocumentState#CONFLICTING}
 * and left alone: there is unsaved work and only a person can say what happens to it.</p>
 */
public final class WorkspaceDocuments implements Disposable {

    private final WorkspaceClient workspace;
    private final DocumentKinds kinds;
    private final Documents documents = new Documents();

    /** Per open document, its watch — released with the document. */
    /**
     * What one open document holds on the wire, so closing it lets go of exactly that.
     *
     * <p>The listener is kept because a {@link WorkspaceClient.Watch} is <b>shared</b> by everything that asked
     * for the same resource: disposing it need not end it, and a listener left behind on a surviving
     * watch goes on applying changes to a document that has been disposed.</p>
     */
    private record Attachment(WorkspaceClient.Watch watch, Connection changes) {
    }

    private final Map<Resource, Attachment> watches = new LinkedHashMap<>();
    private final Map<Document, SharedDocument> shared = new LinkedHashMap<>();
    /** Closed, and still to hand over what was typed last. */
    private final List<SharedDocument> closing = new ArrayList<>();

    /** How often unsaved work is written to the backup store, in milliseconds of edit activity. */
    public static final long BACKUP_DEBOUNCE_MILLIS = 1000L;

    /** A document opened for the first time. */
    public final Signal.Value<Document> onDidOpen = new Signal.Value<>();

    /** Its last reference went. */
    public final Signal.Value<Document> onDidClose = new Signal.Value<>();

    /** Any document's state moved. */
    public final Signal.Pair<Document, DocumentState> onDidChangeState = new Signal.Pair<>();

    /** A document was written. */
    public final Signal.Value<Document> onDidSave = new Signal.Value<>();

    /**
     * Runs before a save takes the bytes. May edit the document; may not refuse it.
     *
     * <p>Trimming trailing whitespace, sorting imports, running a formatter. VS Code's
     * {@code onWillSaveTextDocument}, minus the veto — a participant that could refuse a save is a
     * participant that can lose somebody's work to a bug in a formatter.</p>
     */
    public final List<BiConsumer<Document, SaveReason>> onWillSave =
            new ArrayList<>();

    /** Why a save is happening, which a participant legitimately branches on. */
    public enum SaveReason {
        EXPLICIT, AUTO_AFTER_DELAY, AUTO_ON_FOCUS_CHANGE, CLOSING
    }

    /** Documents backed up within the last interval, and those typed in since. */
    private final Set<Document> cooling = new LinkedHashSet<>();
    private final Set<Document> unsaved = new LinkedHashSet<>();
    private final Supplier<JobScheduler> jobs;

    public WorkspaceDocuments(WorkspaceClient workspace, DocumentKinds kinds) {
        this(workspace, kinds, JobScheduler::shared);
    }

    public WorkspaceDocuments(WorkspaceClient workspace, DocumentKinds kinds, Supplier<JobScheduler> jobs) {
        this.jobs = Objects.requireNonNull(jobs, "jobs");
        this.workspace = Objects.requireNonNull(workspace, "workspace");
        this.kinds = Objects.requireNonNull(kinds, "kinds");
        documents.onDidOpen.connect(onDidOpen::emit);
        documents.onDidClose.connect(document -> {
            release(watches.remove(document.resource()));
            SharedDocument edited = shared.remove(document);
            if (edited != null) {
                closing.add(edited);
                edited.close();
                closing.removeIf(SharedDocument::hasLeft);
            }
            ContentProvider.Watcher watcher = outside.remove(document);
            if (watcher != null) watcher.dispose();
            // THE UNWATCH TAKES THIS CLIENT OUT OF THE PATH'S PRESENCE, so there is nothing to
            // withdraw -- only the memo of what the server was told, which describes a document that
            // no longer exists.
            reportedEditing.remove(document.resource());
            onDidClose.emit(document);
        });
        // THE SERVER'S CASE RULE, asked once it has answered. Until then the conservative assumption
        // holds -- see FsHello.unknown, and why the failure it produces is the one an etag catches.
        //
        // HELD, because this is the one subscription that points the WRONG WAY down the lifetimes: a
        // WorkspaceClient is per connection and a store is per workbench, so a dropped connection here keeps
        // the store, its DocumentKinds, and -- through the kind whose model factory captures it -- the
        // whole workbench that built them. It is the exact path a heap walk found from
        // ContentProviders.onDidChange to a workbench that had been disposed.
        lifetime.add(workspace.onDidGreet.connect(hello ->
                documents.setKeyStrategy(workspace.documentKeyStrategy())));
        lifetime.add(workspace.onDidChangeText.connect(state -> {
            for (SharedDocument each : editedTogether()) each.receive(state);
            closing.removeIf(SharedDocument::hasLeft);
        }));
        lifetime.add(workspace.onDidMovePeer.connect(peer -> {
            for (SharedDocument each : editedTogether()) each.receive(peer);
        }));
        lifetime.add(workspace.onDidReconnect.connect(() -> {
            for (SharedDocument each : editedTogether()) each.rejoin();
        }));
    }

    private List<SharedDocument> editedTogether() {
        List<SharedDocument> all = new ArrayList<>(shared.values());
        all.addAll(closing);
        return all;
    }

    /** What this store subscribed to on something that outlives it. @see #dispose() */
    private final ConnectionGroup lifetime = new ConnectionGroup();

    /**
     * Lets go of the workspace, and of every document this store is still holding open.
     *
     * <p>Called by whatever built it — a workbench — and never by the workspace, which does not know
     * how many stores are reading it.</p>
     */
    @Override
    public void dispose() {
        flushBackups();
        lifetime.disconnectAll();
        for (SharedDocument each : editedTogether()) each.leave();
        shared.clear();
        closing.clear();
        for (Attachment held : watches.values()) release(held);
        watches.clear();
        for (ContentProvider.Watcher watcher : outside.values()) watcher.dispose();
        outside.clear();
    }

    // ── Opening ─────────────────────────────────────────────────────────────────────────────────

    /**
     * Opens a document, reading it if nothing has it open yet.
     *
     * <p>A second caller for one resource joins the document already open rather than reading it
     * again — which is what makes two split panes one document, and the Problems panel's hold and the
     * tab's hold the same object.</p>
     */
    public CgReply<DocumentReference> open(Resource resource) {
        return open(resource, null);
    }

    /**
     * The same, opened <b>as</b> a named kind rather than as the file's name suggests.
     *
     * <p>"Open With…", and a caller that knows something the name does not — a generated shader source
     * has no extension of its own and is GLSL.</p>
     *
     * <p><b>It can only apply on the first open, and says so rather than pretending.</b> A
     * {@link DocumentKind} is a model as well as an editor, and a document is one per resource, so
     * opening a file that is already open under another kind would mean two models writing one file.
     * That is refused with a conflict naming the kind it IS open as. The alternative — quietly joining
     * the open document — hands the caller a tab that looks like the one they asked for and is not, and
     * an "Open With" that silently does nothing is worse than one that explains itself.</p>
     */
    public CgReply<DocumentReference> open(Resource resource, @Nullable String preferredKindId) {
        Document existing = documents.get(resource);
        if (existing != null) {
            if (preferredKindId != null && !preferredKindId.equals(existing.kind().id())) {
                return CgReply.failed(FsError.of(FsError.CONFLICT, resource.name()
                        + " is already open as " + existing.kind().displayName()
                        + "; close it before opening it as something else"));
            }
            DocumentReference reference = documents.reference(resource);
            return CgReply.of(reference);
        }

        DocumentKind kind = preferredKindId == null
                ? kinds.forResource(resource) : kinds.byId(preferredKindId);
        if (kind == null) {
            return CgReply.failed(FsError.of(FsError.INVALID_PATH, preferredKindId == null
                    ? "nothing knows how to open " + resource
                    : "no document kind '" + preferredKindId + "' is registered"));
        }

        CgPendingReply<DocumentReference> opened = new CgPendingReply<>(null);
        boolean fromServer = resource.isProject();
        // ONE DOOR. A project resource goes over the wire; a decompiled class or a generated shader goes
        // to whatever registered its scheme. Routing here is what makes this the ONE open lane -- the
        // second lane existed because there was nowhere else to say it.
        Path disk = !fromServer && kind.readsFromDisk(resource) ? workspace.diskPath(resource) : null;
        CgReply<FileOperations.Content> read = disk == null ? workspace.readHeld(resource)
                : CgReply.of(new FileOperations.Content(new byte[0], stamp(resource)));
        read.onError(opened::fail)
                .then(content -> {
                    Document document;
                    try {
                        document = new Document(resource, kind, disk == null
                                ? kind.createModel(resource, content.bytes()) : new FileDocumentModel(disk));
                    } catch (RuntimeException undecodable) {
                        // A model that cannot take the bytes must FAIL rather than open empty: an empty
                        // document reports itself modified against the file it could not read, and the
                        // first save writes that emptiness over somebody's work.
                        opened.fail(FsError.of(FsError.FAILED,
                                resource + " could not be opened: " + undecodable));
                        return;
                    }
                    // THE ETAG THE BYTES CAME WITH, not a second round trip for it. The read
                    // already knows -- it is in the response the content arrived in -- and asking again
                    // paid a `stat` per open for an answer that could also have MOVED in between, which
                    // is an etag quoting a file nobody read.
                    document.setEtag(content.etag());
                    document.setState(DocumentState.CLEAN);
                    DocumentReference reference = documents.open(resource, ignored -> document);
                    // THE SERVER'S FILES, AND A PROVIDER'S THAT SOMETHING ELSE CAN WRITE. A decompiled class is
                    // neither, so watching one subscribes to an event that can never arrive.
                    ContentProvider.Watcher watcher = null;
                    if (fromServer) {
                        if (document.model() instanceof TextDocumentModel text) {
                            shared.put(document,
                                    new SharedDocument(workspace, document, text, this::sharedMoved));
                        }
                    } else {
                        ContentProvider provider = workspace.providerFor(resource);
                        if (provider != null) watcher = provider.watch(resource);
                        if (watcher != null) outside.put(document, watcher);
                    }
                    if (fromServer || watcher != null) attach(document);
                    opened.resolve(reference);
                });
        return opened;
    }

    private String stamp(Resource resource) {
        ContentProvider provider = workspace.providerFor(resource);
        return provider == null ? "" : provider.stamp(resource);
    }

    /** Another reference on a document already open, or null. */
    @Nullable
    public DocumentReference reference(Resource resource) {
        return documents.reference(resource);
    }

    @Nullable
    public Document get(Resource resource) {
        return documents.get(resource);
    }

    public List<Document> all() {
        return documents.all();
    }

    public List<Document> dirty() {
        return documents.dirty();
    }

    /** Watches the file and reports this client's dirtiness, so the other side can say who is editing. */
    private void attach(Document document) {
        watchFor(document);
        // THE SUBSCRIPTION MOVES WITH THE FILE, and it is a real unwatch-and-watch rather than a
        // re-keying of the map: the server watches a PATH, so a document that only moved its own key
        // went on being told about where it used to be and heard nothing about where it now is. A
        // renamed file went deaf until it was closed and reopened. Filing it under the new resource
        // also matters on close, which looks the watch up by the resource the document has now.
        document.onDidChangeResource.connect((from, to) -> {
            release(watches.remove(from));
            watchFor(document);
            SharedDocument edited = shared.get(document);
            if (edited != null) edited.rejoin();
        });
        document.onDidChangeState.connect(state -> {
            onDidChangeState.emit(document, state);
            reportEditing(document);
        });
        document.onDidChange.connect(() -> backupSoon(document));
    }

    /** Applies what was done to the watched files that are not the server's. Once a frame. */
    public void pollOutside() {
        if (outside.isEmpty()) return;
        for (Map.Entry<Document, ContentProvider.Watcher> each : new ArrayList<>(outside.entrySet())) {
            FsMessages.FileChange change = each.getValue().poll();
            if (change != null) applyChange(each.getKey(), change);
        }
    }

    private final Map<Document, ContentProvider.Watcher> outside = new LinkedHashMap<>();

    /** Subscribes to wherever the document is now, and files it under that. */
    private void watchFor(Document document) {
        if (!document.resource().isProject()) return;
        WorkspaceClient.Watch watch = workspace.watch(document.resource(), false);
        Connection listening = watch.onChanged.connect(changes -> {
            for (FsMessages.FileChange change : changes) {
                // MATCHED ON EITHER END, for the reason WorkspaceClient.deliver records: a rename's `path` is
                // where the file went, and this document is still sitting at where it came FROM.
                if (Resource.parse(change.path()).equals(document.resource())
                        || (!change.from().isEmpty()
                        && Resource.parse(change.from()).equals(document.resource()))) {
                    applyChange(document, change);
                }
            }
        });
        watches.put(document.resource(), new Attachment(watch, listening));
    }

    /** Lets go of one attachment: the listener first, then this holder's claim on the watch. */
    private void release(@Nullable Attachment held) {
        if (held == null) return;
        held.changes().disconnect();
        held.watch().dispose();
    }

    /**
     * Tells the server when this client's dirtiness <b>changes</b>, and only then.
     *
     * <p>Sent on the transition rather than on every state change, because a state change is not the
     * same event: a document goes STALE and back to CLEAN without anybody having typed, and a reload
     * moves it twice. What the far side needs is the edge.</p>
     */
    private void reportEditing(Document document) {
        boolean dirty = document.isDirty();
        Boolean told = reportedEditing.get(document.resource());
        if (told != null && told == dirty) return;
        reportedEditing.put(document.resource(), dirty);
        // A file outside the project is this computer's own business
        if (document.resource().isProject()) workspace.setEditing(document.resource(), dirty);
    }

    /** Per open document, the last dirtiness the server was told. @see #reportEditing */
    private final Map<Resource, Boolean> reportedEditing = new LinkedHashMap<>();

    // ── What a change on the server means ───────────────────────────────────────────────────────

    private void applyChange(Document document, FsMessages.FileChange change) {
        switch (change.kind()) {
            case DELETED -> {
                SharedDocument edited = shared.remove(document);
                if (edited != null) edited.leave();
                document.setState(DocumentState.ORPHANED);
            }
            case RENAMED -> {
                // ONE EVENT, carrying both ends. It arrived as a deletion before, so the client closed
                // the tab -- and the document is the identity, so a rename moves it rather than
                // replacing it. @see Document#retarget
                Resource renamed = Resource.parse(change.path());
                // A server names only its own files, never one on this computer
                if (!renamed.isProject()) return;
                documents.retarget(document.resource(), renamed);
                document.setEtag(change.etag());
            }
            case CREATED, MODIFIED -> {
                // A shared text hears of the file from the server, which merges it
                if (editedWith(document) != null) return;
                // ALREADY WHAT WE HOLD. Every client hears about its own writes, so this is mostly a
                // document being told about the save it just made -- and re-reading the file it just
                // wrote is a round trip to arrive where it already is.
                String etag = document.model() instanceof FileDocumentModel ? stamp(document.resource()) : change.etag();
                if (!etag.isEmpty() && etag.equals(document.etag())) {
                    // Put back as it was: there is a file to save to again
                    if (document.state() == DocumentState.ORPHANED) {
                        document.setState(document.isDirty() ? DocumentState.DIRTY : DocumentState.CLEAN);
                    }
                    return;
                }
                if (document.isDirty()) {
                    // UNSAVED WORK. Only a person can say what happens to it, and until they do the
                    // document is left exactly as it is.
                    document.setState(DocumentState.CONFLICTING);
                } else {
                    document.setState(DocumentState.STALE);
                    reload(document);
                }
            }
        }
    }

    /** Takes the server's copy. Refused while dirty unless forced, for the reason above. */
    public CgReply<Void> reload(Document document) {
        return reload(document, false);
    }

    public CgReply<Void> reload(Document document, boolean force) {
        if (document.isDirty() && !force) {
            return CgReply.failed(FsError.conflict(
                    "there is unsaved work; reloading would discard it", document.etag()));
        }
        if (document.model() instanceof FileDocumentModel) {
            document.adopt(new byte[0], stamp(document.resource()));
            return CgReply.of(null);
        }
        CgPendingReply<Void> done = new CgPendingReply<>(null);
        // THE ONE DOOR, exactly as the open path takes. Read straight through `files().read` this took
        // the response's `content` and stopped, so a file over the server's inline limit came back
        // EMPTY: an external change to a big file replaced the document with nothing and marked it
        // clean, and the next save wrote that over the file. It also could not reload a resource a
        // PROVIDER serves, having nowhere to ask.
        workspace.read(document.resource())
                .onError(error -> {
                    document.setState(DocumentState.FAILED);
                    done.fail(error);
                })
                .then(response -> {
                    // A RELOAD THAT BRINGS BACK WHAT WE ALREADY HOLD IS NOT A RELOAD.
                    //
                    // `adopt` clears the undo history, and rightly: an entry recorded before a genuine
                    // reload holds an inverse taken against content that has been replaced. But the file
                    // arriving unchanged replaces nothing, and clearing there loses a session's undo for
                    // no reason at all -- silently, since the tree looks identical afterwards. Reported
                    // as "ctrl+z did nothing and that history just got lost", which is exactly how it
                    // presents: nothing on screen moves, and there is no longer anything to undo.
                    //
                    // Reached by ordinary means. Every client hears about its own writes and `applyChange`
                    // filters those by etag -- but a stat-derived etag that differs while the bytes do
                    // not (a second writer, a touched mtime, a coalesced watch tick) walks straight past
                    // that guard and lands here. The bytes are the only thing that actually settles it.
                    if (Arrays.equals(response.bytes(), document.model().encode())) {
                        document.markSaved(response.etag());
                        discardBackup(document);
                        done.resolve(null);
                        return;
                    }
                    document.adopt(response.bytes(), response.etag());
                    discardBackup(document);
                    done.resolve(null);
                });
        return done;
    }

    // ── Saving ──────────────────────────────────────────────────────────────────────────────────

    public CgReply<Void> save(Document document) {
        return save(document, SaveReason.EXPLICIT, false);
    }

    /**
     * Writes the document, quoting the etag it last saw.
     *
     * @param force write regardless of the etag — the deliberate "mine wins" a person chooses in a
     *              conflict dialog, and never a default
     */
    public CgReply<Void> save(Document document, SaveReason reason, boolean force) {
        for (BiConsumer<Document, SaveReason> participant : onWillSave) {
            participant.accept(document, reason);
        }
        CgPendingReply<Void> done = new CgPendingReply<>(null);
        SharedDocument edited = editedWith(document);
        if (edited != null) {
            // The server writes its own text, once it has everything typed here
            edited.whenSettled(() -> {
                if (editedWith(document) != null) saveShared(document, done);
                else write(document, force, done);
            });
            return done;
        }
        write(document, force, done);
        return done;
    }

    /** Writes this editor's own copy, for a document nobody shares. */
    private void write(Document document, boolean force, CgPendingReply<Void> done) {
        byte[] content = document.model().encode();
        // THE CONTENT'S IDENTITY, not the change count: what was written is what this document must
        // compare itself against afterwards, and undoing back to it must read as clean.
        int savedAt = document.contentVersion();

        workspace.write(document.resource(), content, force ? null : document.etag())
                .onError(error -> {
                    if (error.is(FsError.CONFLICT)) {
                        // THE ETAG THE FILE ACTUALLY HOLDS, as a field. A conflict without it is a
                        // conflict nothing can resolve but an unconditional overwrite.
                        document.setEtag(FsError.actualEtag(error));
                        document.setState(DocumentState.CONFLICTING);
                    }
                    done.fail(error);
                })
                .then(etag -> {
                    // THE VERSION AT THE MOMENT THE BYTES WERE TAKEN, not now: an edit made while the
                    // write was crossing the wire must leave the document dirty afterwards, and a byte
                    // comparison cannot express that.
                    document.markSavedAt(savedAt, etag);
                    recordHistory(document, content);
                    // WHAT IS LEFT UNSAVED, not "a save happened". An edit made while the write was
                    // crossing the wire is not in the bytes that were written, so an unconditional
                    // discard here takes away the only copy of it -- and leaves nothing until the next
                    // keystroke writes one. Clean discards, dirty re-writes against the new etag.
                    backup(document);
                    onDidSave.emit(document);
                    done.resolve(null);
                });
    }

    @Nullable
    private SharedDocument editedWith(Document document) {
        SharedDocument edited = shared.get(document);
        return edited == null || edited.hasLeft() ? null : edited;
    }

    /**
     * Puts a backup back into its freshly opened document. A text edited together takes it only while the server's
     * copy is saved and unmoved since; otherwise this document leaves it, so the next save meets the difference.
     *
     * @param restored told whether the file moved since the backup was taken; not run when the backup adds nothing
     */
    public void restore(Document document, Backup.Entry entry, Consumer<Boolean> restored) {
        SharedDocument edited = editedWith(document);
        if (edited != null) edited.whenSettled(() -> restoreInto(document, entry, restored));
        else restoreInto(document, entry, restored);
    }

    private void restoreInto(Document document, Backup.Entry entry, Consumer<Boolean> restored) {
        // Gone since the offer was read: the server has taken those edits, and may have merged others over them
        if (restorable().stream().noneMatch(left -> left.resource().equals(entry.resource()))) return;
        // A backup is a claim of unsaved work, not proof: one the text already holds would mark an untouched file
        if (Arrays.equals(entry.content(), document.model().encode())) {
            discardBackup(entry.resource());
            return;
        }
        // Read before the adopt, which replaces it with the backup's
        String fileEtag = document.etag();
        boolean moved = fileEtag != null && entry.etag() != null && !fileEtag.equals(entry.etag());
        SharedDocument edited = editedWith(document);
        if (edited != null && (moved || document.isDirty())) edited.leave();
        document.adoptUnsaved(entry.content(), entry.etag());
        restored.accept(moved);
    }

    private void saveShared(Document document, CgPendingReply<Void> done) {
        byte[] content = document.model().encode();
        int savedAt = document.contentVersion();
        workspace.calls().send(FsMethods.TEXT_SAVE, new FsMessages.PathRequest(document.resource().toString()))
                .onError(done::fail)
                .then(answer -> {
                    document.markSavedAt(savedAt, answer.etag());
                    recordHistory(document, content);
                    backup(document);
                    onDidSave.emit(document);
                    done.resolve(null);
                });
    }

    private void sharedMoved(SharedDocument edited) {
        // Unsent typing is only here, so it is backed up until the server has it
        if (edited.isSettled()) backupShared(edited);
        else backupSoon(edited.document());
        reportEditing(edited.document());
    }

    private void backupShared(SharedDocument edited) {
        Backup store = workspace.backup();
        Document document = edited.document();
        unsaved.remove(document);
        // Nothing typed here: the backup under this name, if any, is one still to be restored
        if (store == null || !edited.typed) return;
        if (edited.isSettled()) {
            edited.typed = false;
            store.discard(document.resource());
        } else {
            store.save(document.resource(), document.model().encode(), document.etag());
        }
    }

    /**
     * The user closed this choosing to lose its unsaved edits. A text edited together keeps them while anybody else
     * has it.
     */
    public void discardOnClose(Resource resource) {
        Document document = documents.get(resource);
        SharedDocument edited = document == null ? null : shared.get(document);
        if (edited != null) edited.discard = true;
        discardBackup(resource);
    }

    /** Back to what is on disk, discarding this client's edits. */
    public CgReply<Void> revert(Document document) {
        return reload(document, true);
    }

    // ── Backup and history ──────────────────────────────────────────────────────────────────────

    /**
     * Keeps the backup in step with whether there is anything to back up.
     *
     * <p>Clean means DISCARD and not merely "nothing to write": a save is not the only way a document
     * stops holding unsaved work, since {@code contentVersion} is the content's identity and comes back
     * when an undo returns to it. Returning early there left the pre-undo bytes on disk, to be offered
     * on the next launch as work the author had taken back — and offered as a CONFLICT rather than
     * discarded as identical if the file had moved meanwhile.</p>
     */
    /**
     * The first edit is backed up at once and what follows at most once in {@link #BACKUP_DEBOUNCE_MILLIS}. A
     * debounce on every keystroke would never write while someone keeps typing.
     */
    private void backupSoon(Document document) {
        SharedDocument edited = editedWith(document);
        if (edited != null ? !edited.typed || edited.isSettled()
                : !document.isDirty() || workspace.backup() == null) {
            backup(document);
        } else if (cooling.contains(document)) {
            unsaved.add(document);
        } else {
            backup(document);
            coolDown(document);
        }
    }

    private void coolDown(Document document) {
        cooling.add(document);
        jobs.get().job(CgJobKey.of(document, "backup"), CgJobLane.BACKGROUND, context -> null)
                .debounce(BACKUP_DEBOUNCE_MILLIS)
                .onDone(ignored -> {
                    cooling.remove(document);
                    if (!unsaved.contains(document)) return;
                    backup(document);
                    coolDown(document);
                })
                .submit();
    }

    /** Backs up now what is still waiting for its turn: before the window, the world or the game goes. */
    public void flushBackups() {
        for (Document document : new ArrayList<>(unsaved)) backup(document);
        Backup store = workspace.backup();
        if (store != null) store.flush();
    }

    private void backup(Document document) {
        SharedDocument together = editedWith(document);
        if (together != null) {
            backupShared(together);
            return;
        }
        unsaved.remove(document);
        Backup store = workspace.backup();
        if (store == null) return;
        if (!document.isDirty()) {
            store.discard(document.resource());
            return;
        }
        store.save(document.resource(), document.model().encode(), document.etag());
    }

    private void discardBackup(Document document) {
        discardBackup(document.resource());
    }

    /**
     * Throws away the backup held for one resource.
     *
     * <p>Public for the restore, which is the one caller that can discover a backup is worth nothing:
     * a save discards its own as it writes, but a backup whose content turns out to match the file has
     * to be dropped by whoever compared them, or it is offered again on every launch for ever.</p>
     */
    public void discardBackup(Resource resource) {
        Backup store = workspace.backup();
        if (store != null) store.discard(resource);
    }

    private void recordHistory(Document document, byte[] content) {
        LocalHistory history = workspace.history();
        if (history != null) history.record(document.resource(), content);
    }

    /**
     * Throws away every offer of unsaved work — the answer when somebody declines to restore it.
     *
     * <p>The half {@link #restorable} needs to be a question rather than a standing obligation: without
     * it a declined offer is made again on every launch, for ever, because nothing has said no.</p>
     */
    public void discardRestorable() {
        Backup store = workspace.backup();
        if (store != null) store.discardAll();
    }

    /**
     * Unsaved work from a previous session, offered as documents.
     *
     * <p>Each comes back <b>dirty against the etag it was in step with</b>, so if the file moved while
     * this client was away the next save is a conflict rather than a silent overwrite.</p>
     */
    public List<Backup.Entry> restorable() {
        Backup store = workspace.backup();
        return store == null ? List.of() : store.restorable();
    }
}
