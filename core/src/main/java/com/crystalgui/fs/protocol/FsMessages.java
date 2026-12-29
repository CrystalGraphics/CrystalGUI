package com.crystalgui.fs.protocol;

import com.crystalgraphics.serialization.CgCodec;
import com.crystalgraphics.serialization.CgCodecs;
import com.crystalgui.text.Change;
import com.crystalgui.text.ChangeSet;
import com.crystalgui.text.Selection;
import com.crystalgui.text.collab.Update;

import java.util.List;

/**
 * Every filesystem payload, as a record with a codec.
 *
 * <p>One codec serves both ends, so a field written on one side is provably the field read on the
 * other. Packing and unpacking by hand at each end cannot give that: a value crosses the wire
 * correctly, is dropped on arrival, and every observable on both sides looks right.</p>
 *
 * <p>Records, so the fields are the type. One {@code CgCodecs.record} per record, so the encoding is stated once
 * and both halves use the same one. A required field that is missing throws naming itself.</p>
 *
 * <p>An unknown field is ignored, but the two ends must speak the same {@link FsHello#VERSION}: the server refuses
 * a client that doesn't.</p>
 */
public final class FsMessages {

    private FsMessages() {
    }

    // ── Shared field names ──────────────────────────────────────────────────────────────────────
    // Package-private and used by the codecs below ONLY. They are not a vocabulary a handler reads:
    // a bare constant is the shape this file exists to remove: nothing outside it
    // spells a wire key.

    private static final String PATH = "path";
    private static final String OP = "op";
    private static final String ETAG = "etag";
    private static final String CONTENT = "content";
    private static final String NAME = "name";
    private static final String ID = "id";

    private static final CgCodec<ScriptingMode> SCRIPTING =
            CgCodecs.xmap(CgCodecs.STRING, ScriptingMode::parse, ScriptingMode::name);

    // ── Requests ────────────────────────────────────────────────────────────────────────────────

    /** The client's greeting: the protocol it speaks. */
    public record HelloRequest(int version) {
    }

    /** A client from before the version was sent speaks 1. */
    public static final CgCodec<HelloRequest> HELLO_REQUEST = CgCodecs.record(
            CgCodecs.optionalField("version", CgCodecs.INT, HelloRequest::version, 1),
            HelloRequest::new);

    /**
     * Asks about one path.
     *
     * @param op a client-generated operation id, or empty for a read. <b>The idempotency key</b>: a
     *           mutation retried after a timeout is answered from the server's recent-operations table
     *           rather than refused as a conflict against the caller's own earlier write
     */
    public record PathRequest(String path, String op) {
        public PathRequest(String path) {
            this(path, "");
        }
    }

    public static final CgCodec<PathRequest> PATH_REQUEST = CgCodecs.record(
            CgCodecs.field(PATH, CgCodecs.STRING, PathRequest::path),
            CgCodecs.optionalField(OP, CgCodecs.STRING, PathRequest::op, ""),
            PathRequest::new);

    /** Asks about two, which is every move. */
    public record MoveRequest(String from, String to, boolean overwrite, String op) {
    }

    public static final CgCodec<MoveRequest> MOVE_REQUEST = CgCodecs.record(
            CgCodecs.field("from", CgCodecs.STRING, MoveRequest::from),
            CgCodecs.field("to", CgCodecs.STRING, MoveRequest::to),
            CgCodecs.optionalField("overwrite", CgCodecs.BOOL, MoveRequest::overwrite, false),
            CgCodecs.optionalField(OP, CgCodecs.STRING, MoveRequest::op, ""),
            MoveRequest::new);

    /**
     * A read, optionally conditional.
     *
     * @param ifNoneMatch an etag the caller already holds. The server answers "unchanged" and sends no
     *                    bytes when it matches — HTTP's own header, and what makes reopening a tab free
     */
    public record ReadRequest(String path, String ifNoneMatch) {
    }

    public static final CgCodec<ReadRequest> READ_REQUEST = CgCodecs.record(
            CgCodecs.field(PATH, CgCodecs.STRING, ReadRequest::path),
            CgCodecs.optionalField("ifNoneMatch", CgCodecs.STRING, ReadRequest::ifNoneMatch, ""),
            ReadRequest::new);

    /**
     * A file's bytes, or the transfer to pull them through.
     *
     * @param unchanged the conditional read matched; {@code content} is empty and means nothing
     * @param transfer  non-empty when the file is too big for one message. The bytes are then pulled
     *                  with {@link FsMethods#READ_CHUNK}
     */
    public record ReadResponse(String etag, byte[] content, boolean unchanged,
                               String transfer, long size) {

        /** What a matched conditional read carries: not sent, and read back as no bytes. */
        static final byte[] NO_CONTENT = new byte[0];

        public ReadResponse {
            if (content == null) content = NO_CONTENT;
        }
    }

    public static final CgCodec<ReadResponse> READ_RESPONSE = CgCodecs.record(
            CgCodecs.optionalField(ETAG, CgCodecs.STRING, ReadResponse::etag, ""),
            CgCodecs.optionalField(CONTENT, CgCodecs.BYTES, ReadResponse::content, ReadResponse.NO_CONTENT),
            CgCodecs.optionalField("unchanged", CgCodecs.BOOL, ReadResponse::unchanged, false),
            CgCodecs.optionalField("transfer", CgCodecs.STRING, ReadResponse::transfer, ""),
            CgCodecs.optionalField("size", CgCodecs.LONG, ReadResponse::size, 0L),
            ReadResponse::new);

    /** One window of a transfer. */
    public record ChunkRequest(String transfer, long offset, int length) {
    }

    public static final CgCodec<ChunkRequest> CHUNK_REQUEST = CgCodecs.record(
            CgCodecs.field("transfer", CgCodecs.STRING, ChunkRequest::transfer),
            CgCodecs.field("offset", CgCodecs.LONG, ChunkRequest::offset),
            CgCodecs.field("length", CgCodecs.INT, ChunkRequest::length),
            ChunkRequest::new);

    /** @param eof whether this window reached the end — how a reader knows to stop asking */
    public record ChunkResponse(byte[] content, boolean eof) {
    }

    public static final CgCodec<ChunkResponse> CHUNK_RESPONSE = CgCodecs.record(
            CgCodecs.field(CONTENT, CgCodecs.BYTES, ChunkResponse::content),
            CgCodecs.optionalField("eof", CgCodecs.BOOL, ChunkResponse::eof, false),
            ChunkResponse::new);

    /** A write, conditional on the etag unless it is empty. */
    public record WriteRequest(String path, byte[] content, String etag, boolean create,
                               boolean overwrite, String op, String upload) {
        public WriteRequest(String path, byte[] content, String etag, boolean create, boolean overwrite,
                            String op) {
            this(path, content, etag, create, overwrite, op, "");
        }
    }

    /** A piece of a file too large for one message, sent before the write that names {@code upload}. */
    public record UploadChunk(String upload, long offset, byte[] content) {
    }

    public static final CgCodec<UploadChunk> UPLOAD_CHUNK = CgCodecs.record(
            CgCodecs.field("upload", CgCodecs.STRING, UploadChunk::upload),
            CgCodecs.field("offset", CgCodecs.LONG, UploadChunk::offset),
            CgCodecs.field(CONTENT, CgCodecs.BYTES, UploadChunk::content),
            UploadChunk::new);

    public static final CgCodec<WriteRequest> WRITE_REQUEST = CgCodecs.record(
            CgCodecs.field(PATH, CgCodecs.STRING, WriteRequest::path),
            CgCodecs.field(CONTENT, CgCodecs.BYTES, WriteRequest::content),
            CgCodecs.optionalField(ETAG, CgCodecs.STRING, WriteRequest::etag, ""),
            CgCodecs.optionalField("create", CgCodecs.BOOL, WriteRequest::create, false),
            CgCodecs.optionalField("overwrite", CgCodecs.BOOL, WriteRequest::overwrite, true),
            CgCodecs.optionalField(OP, CgCodecs.STRING, WriteRequest::op, ""),
            CgCodecs.optionalField("upload", CgCodecs.STRING, WriteRequest::upload, ""),
            WriteRequest::new);

    /** What every mutation answers: the etag the file now holds. */
    public record EtagResponse(String etag) {
    }

    public static final CgCodec<EtagResponse> ETAG_RESPONSE = CgCodecs.record(
            CgCodecs.optionalField(ETAG, CgCodecs.STRING, EtagResponse::etag, ""),
            EtagResponse::new);

    // ── Directory entries ───────────────────────────────────────────────────────────────────────

    public record StatResponse(String etag, boolean directory, long size, long mtime,
                               boolean binary) {
    }

    public static final CgCodec<StatResponse> STAT_RESPONSE = CgCodecs.record(
            CgCodecs.optionalField(ETAG, CgCodecs.STRING, StatResponse::etag, ""),
            CgCodecs.optionalField("dir", CgCodecs.BOOL, StatResponse::directory, false),
            CgCodecs.optionalField("size", CgCodecs.LONG, StatResponse::size, 0L),
            CgCodecs.optionalField("mtime", CgCodecs.LONG, StatResponse::mtime, 0L),
            CgCodecs.optionalField("binary", CgCodecs.BOOL, StatResponse::binary, false),
            StatResponse::new);

    // ── Projects ────────────────────────────────────────────────────────────────────────────────

    // ── The trash ───────────────────────────────────────────────────────────────────────────────

    /**
     * One recoverable deletion.
     *
     * @param path      where it came from, and where a restore puts it back
     * @param actor     who deleted it — a shared workspace's trash holds everybody's
     * @param deletedAt milliseconds since the epoch
     * @param size      total bytes held, which for a directory is the whole subtree
     */
    public record TrashEntry(String id, String path, String actor, long deletedAt,
                             boolean directory, long size) {
    }

    public static final CgCodec<TrashEntry> TRASH_ENTRY = CgCodecs.record(
            CgCodecs.field(ID, CgCodecs.STRING, TrashEntry::id),
            CgCodecs.field(PATH, CgCodecs.STRING, TrashEntry::path),
            CgCodecs.optionalField("actor", CgCodecs.STRING, TrashEntry::actor, ""),
            CgCodecs.optionalField("at", CgCodecs.LONG, TrashEntry::deletedAt, 0L),
            CgCodecs.optionalField("dir", CgCodecs.BOOL, TrashEntry::directory, false),
            CgCodecs.optionalField("size", CgCodecs.LONG, TrashEntry::size, 0L),
            TrashEntry::new);

    /** What is recoverable in one project, newest first. */
    public record TrashListResponse(List<TrashEntry> entries) {
    }

    public static final CgCodec<TrashListResponse> TRASH_LIST_RESPONSE = CgCodecs.record(
            CgCodecs.optionalField("entries", CgCodecs.listOf(TRASH_ENTRY), TrashListResponse::entries, List.of()),
            TrashListResponse::new);

    /** A project's own icon: its file's name in {@code .crystal}, and its contents' hash. */
    public record IconFile(String name, String hash) {
        public static final IconFile NONE = new IconFile("", "");
    }

    public static final CgCodec<IconFile> ICON_FILE = CgCodecs.record(
            CgCodecs.optionalField("name", CgCodecs.STRING, IconFile::name, ""),
            CgCodecs.optionalField("hash", CgCodecs.STRING, IconFile::hash, ""),
            IconFile::new);

    public record ProjectEntry(String id, String displayName, List<String> sourceRoots,
                               List<String> excludes, int color, String folder, IconFile icon, IconFile iconDark,
                               boolean opened) {
    }

    public static final CgCodec<ProjectEntry> PROJECT = CgCodecs.record(
            CgCodecs.field(ID, CgCodecs.STRING, ProjectEntry::id),
            CgCodecs.optionalField("displayName", CgCodecs.STRING, ProjectEntry::displayName, ""),
            CgCodecs.optionalField("sourceRoots", CgCodecs.listOf(CgCodecs.STRING), ProjectEntry::sourceRoots, List.of()),
            CgCodecs.optionalField("excludes", CgCodecs.listOf(CgCodecs.STRING), ProjectEntry::excludes, List.of()),
            CgCodecs.optionalField("color", CgCodecs.INT, ProjectEntry::color, 0),
            CgCodecs.optionalField("folder", CgCodecs.STRING, ProjectEntry::folder, ""),
            CgCodecs.optionalField("icon", ICON_FILE, ProjectEntry::icon, IconFile.NONE),
            CgCodecs.optionalField("iconDark", ICON_FILE, ProjectEntry::iconDark, IconFile.NONE),
            CgCodecs.optionalField("opened", CgCodecs.BOOL, ProjectEntry::opened, false),
            ProjectEntry::new);

    /**
     * A project to make: its name, and what it starts with.
     *
     * <pre>{@code
     * new CreateProjectRequest("Quest Board", true, false)                  // Java, in the next colour
     * new CreateProjectRequest("Quest Board 2", false, false).copyOf("quest-board", true).color(3)
     * }</pre>
     *
     * @param color    the icon's colour, or -1 for the next one
     * @param copyFrom the id of a project whose files it starts with, or empty
     * @param copyIcon whether the copy keeps that project's icon
     */
    public record CreateProjectRequest(String name, boolean java, boolean js, int color, String copyFrom,
                                       boolean copyIcon) {

        public CreateProjectRequest(String name, boolean java, boolean js) {
            this(name, java, js, -1, "", true);
        }

        public CreateProjectRequest color(int color) {
            return new CreateProjectRequest(name, java, js, color, copyFrom, copyIcon);
        }

        public CreateProjectRequest copyOf(String project, boolean icon) {
            return new CreateProjectRequest(name, java, js, color, project, icon);
        }
    }

    public static final CgCodec<CreateProjectRequest> CREATE_PROJECT_REQUEST = CgCodecs.record(
            CgCodecs.field("name", CgCodecs.STRING, CreateProjectRequest::name),
            CgCodecs.optionalField("java", CgCodecs.BOOL, CreateProjectRequest::java, false),
            CgCodecs.optionalField("js", CgCodecs.BOOL, CreateProjectRequest::js, false),
            CgCodecs.optionalField("color", CgCodecs.INT, CreateProjectRequest::color, -1),
            CgCodecs.optionalField("copyFrom", CgCodecs.STRING, CreateProjectRequest::copyFrom, ""),
            CgCodecs.optionalField("copyIcon", CgCodecs.BOOL, CreateProjectRequest::copyIcon, true),
            CreateProjectRequest::new);

    public record ProjectsResponse(List<ProjectEntry> projects) {
    }

    public static final CgCodec<ProjectsResponse> PROJECTS_RESPONSE = CgCodecs.record(
            CgCodecs.optionalField("projects", CgCodecs.listOf(PROJECT), ProjectsResponse::projects, List.of()),
            ProjectsResponse::new);

    // ── What the server says without being asked ────────────────────────────────────────────────

    /**
     * One thing that happened to one path.
     *
     * <p>{@code created} and {@code renamed} are new at F3. The wire carried {@code modified} and
     * {@code deleted} only, so an external rename arrived as a deletion and a creation in a folder you
     * had expanded arrived as nothing at all.
     */
    public enum ChangeKind {
        CREATED, MODIFIED, DELETED, RENAMED
    }

    /**
     * @param from   set only for a {@link ChangeKind#RENAMED}, which is ONE event and never a pair
     * @param author who asked for this, or empty when nothing here did — a filesystem event carries no
     *               name, because the OS does not know who was asking. Empty therefore means
     *               <b>outside the workspace</b>, not unknown: a change the server performed always
     *               names its actor
     */
    public record FileChange(String path, ChangeKind kind, String etag, String from, String author,
                             boolean directory) {
        public FileChange(String path, ChangeKind kind, String etag, String from, String author) {
            this(path, kind, etag, from, author, false);
        }

        public FileChange(String path, ChangeKind kind, String etag, String from) {
            this(path, kind, etag, from, "", false);
        }

        public FileChange(String path, ChangeKind kind, String etag) {
            this(path, kind, etag, "", "", false);
        }

        /** Whether somebody on this workspace did it, as opposed to something outside it. */
        public boolean byPeer() {
            return !author.isEmpty();
        }

        public FileChange by(String who) {
            return new FileChange(path, kind, etag, from, who == null ? "" : who, directory);
        }
    }

    /**
     * @param epoch the epoch of the client's copy, empty for none
     * @param since the revision of the client's copy
     */
    public record SubscribeRequest(String project, String epoch, long since) {
    }

    public static final CgCodec<SubscribeRequest> SUBSCRIBE_REQUEST = CgCodecs.record(
            CgCodecs.field("project", CgCodecs.STRING, SubscribeRequest::project),
            CgCodecs.optionalField("epoch", CgCodecs.STRING, SubscribeRequest::epoch, ""),
            CgCodecs.optionalField("since", CgCodecs.LONG, SubscribeRequest::since, 0L),
            SubscribeRequest::new);

    /**
     * One file or folder of a project.
     *
     * @param path   within the project
     * @param hash   of a file's content; empty for a folder, or a file that could not be read
     * @param author who last changed it through the workspace, or empty
     */
    public record TreeEntry(String path, boolean directory, long size, long mtime, String hash, String author) {
    }

    public static final CgCodec<TreeEntry> TREE_ENTRY = CgCodecs.record(
            CgCodecs.field(PATH, CgCodecs.STRING, TreeEntry::path),
            CgCodecs.optionalField("directory", CgCodecs.BOOL, TreeEntry::directory, false),
            CgCodecs.optionalField("size", CgCodecs.LONG, TreeEntry::size, 0L),
            CgCodecs.optionalField("mtime", CgCodecs.LONG, TreeEntry::mtime, 0L),
            CgCodecs.optionalField("hash", CgCodecs.STRING, TreeEntry::hash, ""),
            CgCodecs.optionalField("author", CgCodecs.STRING, TreeEntry::author, ""),
            TreeEntry::new);

    public record Removed(String path, String author) {
    }

    public static final CgCodec<Removed> REMOVED = CgCodecs.record(
            CgCodecs.field(PATH, CgCodecs.STRING, Removed::path),
            CgCodecs.optionalField("author", CgCodecs.STRING, Removed::author, ""),
            Removed::new);

    /**
     * What changed in a project.
     *
     * @param full whether {@code entries} is the whole tree, replacing the copy
     */
    public record ProjectDelta(String project, String epoch, long revision, boolean full, List<TreeEntry> entries,
                               List<Removed> removed) {
    }

    public static final CgCodec<ProjectDelta> PROJECT_DELTA = CgCodecs.record(
            CgCodecs.field("project", CgCodecs.STRING, ProjectDelta::project),
            CgCodecs.field("epoch", CgCodecs.STRING, ProjectDelta::epoch),
            CgCodecs.field("revision", CgCodecs.LONG, ProjectDelta::revision),
            CgCodecs.optionalField("full", CgCodecs.BOOL, ProjectDelta::full, false),
            CgCodecs.optionalField("entries", CgCodecs.listOf(TREE_ENTRY), ProjectDelta::entries, List.of()),
            CgCodecs.optionalField("removed", CgCodecs.listOf(REMOVED), ProjectDelta::removed, List.of()),
            ProjectDelta::new);

    /** @param editing whether that peer has unsaved changes, not merely the file open */
    public record PresenceEntry(String path, String who, boolean editing) {
    }

    public static final CgCodec<PresenceEntry> PRESENCE_ENTRY = CgCodecs.record(
            CgCodecs.field(PATH, CgCodecs.STRING, PresenceEntry::path),
            CgCodecs.field("who", CgCodecs.STRING, PresenceEntry::who),
            CgCodecs.optionalField("editing", CgCodecs.BOOL, PresenceEntry::editing, false),
            PresenceEntry::new);

    public record PresenceNotification(List<PresenceEntry> entries) {
    }

    public static final CgCodec<PresenceNotification> PRESENCE_NOTIFICATION = CgCodecs.record(
            CgCodecs.optionalField("presence", CgCodecs.listOf(PRESENCE_ENTRY), PresenceNotification::entries, List.of()),
            PresenceNotification::new);

    /**
     * What an actor may do with one project.
     *
     * <p>{@code scripting} is additive and defaults to {@link ScriptingMode#LIVE} on both ends, so a
     * client talking to a server that has never heard of it behaves exactly as it did.</p>
     */
    public record ProjectCapability(String project, boolean mayRead, boolean mayWrite,
                                    ScriptingMode scripting) {

        public ProjectCapability(String project, boolean mayRead, boolean mayWrite) {
            this(project, mayRead, mayWrite, ScriptingMode.LIVE);
        }
    }

    public static final CgCodec<ProjectCapability> CAPABILITY = CgCodecs.record(
            CgCodecs.field("project", CgCodecs.STRING, ProjectCapability::project),
            CgCodecs.optionalField("read", CgCodecs.BOOL, ProjectCapability::mayRead, false),
            CgCodecs.optionalField("write", CgCodecs.BOOL, ProjectCapability::mayWrite, false),
            CgCodecs.optionalField("run", SCRIPTING, ProjectCapability::scripting, ScriptingMode.LIVE),
            ProjectCapability::new);

    public record CapabilitiesNotification(List<ProjectCapability> capabilities) {
    }

    public static final CgCodec<CapabilitiesNotification> CAPABILITIES_NOTIFICATION = CgCodecs.record(
            CgCodecs.optionalField("caps", CgCodecs.listOf(CAPABILITY), CapabilitiesNotification::capabilities, List.of()),
            CapabilitiesNotification::new);

    // ── Text edited together ────────────────────────────────────────────────────────────────────

    public static final CgCodec<Change> CHANGE = CgCodecs.record(
            CgCodecs.field("from", CgCodecs.INT, Change::from),
            CgCodecs.field("to", CgCodecs.INT, Change::to),
            CgCodecs.optionalField("insert", CgCodecs.STRING, Change::insert, ""),
            Change::new);

    public static final CgCodec<ChangeSet> CHANGE_SET = CgCodecs.record(
            CgCodecs.field("length", CgCodecs.INT, ChangeSet::lengthBefore),
            CgCodecs.field("changes", CgCodecs.listOf(CHANGE), ChangeSet::changes),
            ChangeSet::of);

    public static final CgCodec<Selection> SELECTION = CgCodecs.record(
            CgCodecs.field("anchor", CgCodecs.INT, Selection::anchor),
            CgCodecs.field("head", CgCodecs.INT, Selection::head),
            Selection::new);

    /** Where one writer's carets are, as of {@code version}. */
    public record TextCarets(String path, String writer, String epoch, long version, List<Selection> selections) {
    }

    public static final CgCodec<TextCarets> TEXT_CARETS = CgCodecs.record(
            CgCodecs.field(PATH, CgCodecs.STRING, TextCarets::path),
            CgCodecs.field("writer", CgCodecs.STRING, TextCarets::writer),
            CgCodecs.field("epoch", CgCodecs.STRING, TextCarets::epoch),
            CgCodecs.field("version", CgCodecs.LONG, TextCarets::version),
            CgCodecs.optionalField("selections", CgCodecs.listOf(SELECTION), TextCarets::selections, List.of()),
            TextCarets::new);

    /** Somebody else's carets; no selections when they have left. */
    public record TextPeer(String epoch, String writer, String name, long version, List<Selection> selections) {
    }

    public static final CgCodec<TextPeer> TEXT_PEER = CgCodecs.record(
            CgCodecs.field("epoch", CgCodecs.STRING, TextPeer::epoch),
            CgCodecs.field("writer", CgCodecs.STRING, TextPeer::writer),
            CgCodecs.optionalField("name", CgCodecs.STRING, TextPeer::name, ""),
            CgCodecs.field("version", CgCodecs.LONG, TextPeer::version),
            CgCodecs.optionalField("selections", CgCodecs.listOf(SELECTION), TextPeer::selections, List.of()),
            TextPeer::new);

    public static final CgCodec<Update> UPDATE = CgCodecs.record(
            CgCodecs.field("writer", CgCodecs.STRING, Update::writer),
            CgCodecs.field("changes", CHANGE_SET, Update::changes),
            Update::new);

    /**
     * Joins the shared text of a file, or catches up with it.
     *
     * @param writer  this editor's id, unique among everyone's
     * @param epoch   the epoch joined before, or {@code ""}
     * @param version the version held of that epoch
     * @param etag    the file as this client read it: a clean text with it is not sent again
     */
    public record TextJoinRequest(String path, String writer, String epoch, long version, String etag) {
    }

    public static final CgCodec<TextJoinRequest> TEXT_JOIN_REQUEST = CgCodecs.record(
            CgCodecs.field(PATH, CgCodecs.STRING, TextJoinRequest::path),
            CgCodecs.field("writer", CgCodecs.STRING, TextJoinRequest::writer),
            CgCodecs.optionalField("epoch", CgCodecs.STRING, TextJoinRequest::epoch, ""),
            CgCodecs.optionalField("version", CgCodecs.LONG, TextJoinRequest::version, 0L),
            CgCodecs.optionalField("etag", CgCodecs.STRING, TextJoinRequest::etag, ""),
            TextJoinRequest::new);

    /**
     * What a joiner is missing: {@code updates} from {@code from}, or, when {@code snapshot}, the whole text.
     * {@code content} is absent from a snapshot when the text is the file as the joiner read it.
     */
    public record TextJoinResponse(String epoch, long version, boolean snapshot, boolean same, String content,
                                   long from, List<Update> updates, boolean dirty, String etag,
                                   List<TextPeer> peers) {
    }

    public static final CgCodec<TextJoinResponse> TEXT_JOIN_RESPONSE = CgCodecs.record(
            CgCodecs.field("epoch", CgCodecs.STRING, TextJoinResponse::epoch),
            CgCodecs.field("version", CgCodecs.LONG, TextJoinResponse::version),
            CgCodecs.optionalField("snapshot", CgCodecs.BOOL, TextJoinResponse::snapshot, false),
            CgCodecs.optionalField("same", CgCodecs.BOOL, TextJoinResponse::same, false),
            CgCodecs.optionalField("content", CgCodecs.STRING, TextJoinResponse::content, ""),
            CgCodecs.optionalField("from", CgCodecs.LONG, TextJoinResponse::from, 0L),
            CgCodecs.optionalField("updates", CgCodecs.listOf(UPDATE), TextJoinResponse::updates, List.of()),
            CgCodecs.optionalField("dirty", CgCodecs.BOOL, TextJoinResponse::dirty, false),
            CgCodecs.field("etag", CgCodecs.STRING, TextJoinResponse::etag),
            CgCodecs.optionalField("peers", CgCodecs.listOf(TEXT_PEER), TextJoinResponse::peers, List.of()),
            TextJoinResponse::new);

    public record TextPushRequest(String path, String writer, String epoch, long version, ChangeSet changes) {
    }

    public static final CgCodec<TextPushRequest> TEXT_PUSH_REQUEST = CgCodecs.record(
            CgCodecs.field(PATH, CgCodecs.STRING, TextPushRequest::path),
            CgCodecs.field("writer", CgCodecs.STRING, TextPushRequest::writer),
            CgCodecs.field("epoch", CgCodecs.STRING, TextPushRequest::epoch),
            CgCodecs.field("version", CgCodecs.LONG, TextPushRequest::version),
            CgCodecs.field("changes", CHANGE_SET, TextPushRequest::changes),
            TextPushRequest::new);

    public record TextPushResponse(boolean accepted) {
    }

    public static final CgCodec<TextPushResponse> TEXT_PUSH_RESPONSE = CgCodecs.record(
            CgCodecs.field("accepted", CgCodecs.BOOL, TextPushResponse::accepted),
            TextPushResponse::new);

    /** @param discard drop unsaved edits if nobody else has the text */
    public record TextLeaveRequest(String path, String writer, boolean discard) {
    }

    public static final CgCodec<TextLeaveRequest> TEXT_LEAVE_REQUEST = CgCodecs.record(
            CgCodecs.field(PATH, CgCodecs.STRING, TextLeaveRequest::path),
            CgCodecs.field("writer", CgCodecs.STRING, TextLeaveRequest::writer),
            CgCodecs.optionalField("discard", CgCodecs.BOOL, TextLeaveRequest::discard, false),
            TextLeaveRequest::new);

    /**
     * What happened to a shared text: {@code updates} from version {@code from}, and whether it is saved now.
     * Pushed to everyone on it, the writer of an update included.
     */
    public record TextState(String path, String epoch, long from, List<Update> updates, boolean dirty, String etag) {
    }

    public static final CgCodec<TextState> TEXT_STATE = CgCodecs.record(
            CgCodecs.field(PATH, CgCodecs.STRING, TextState::path),
            CgCodecs.field("epoch", CgCodecs.STRING, TextState::epoch),
            CgCodecs.field("from", CgCodecs.LONG, TextState::from),
            CgCodecs.optionalField("updates", CgCodecs.listOf(UPDATE), TextState::updates, List.of()),
            CgCodecs.optionalField("dirty", CgCodecs.BOOL, TextState::dirty, false),
            CgCodecs.field("etag", CgCodecs.STRING, TextState::etag),
            TextState::new);
}
