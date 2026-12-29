package com.crystalgui.fs.protocol;

import static com.crystalgui.fs.protocol.FsMessages.TEXT_CARETS;
import com.crystalgui.fs.protocol.FsMessages.TextCarets;
import com.crystalgui.fs.protocol.FsMessages.UploadChunk;
import static com.crystalgui.fs.protocol.FsMessages.UPLOAD_CHUNK;
import static com.crystalgui.fs.protocol.FsMessages.PROJECT;
import static com.crystalgui.fs.protocol.FsMessages.PROJECT_DELTA;
import static com.crystalgui.fs.protocol.FsMessages.SUBSCRIBE_REQUEST;
import com.crystalgui.fs.protocol.FsMessages.SubscribeRequest;
import com.crystalgui.fs.protocol.FsMessages.ProjectDelta;
import com.crystalgui.fs.protocol.FsMessages.CapabilitiesNotification;
import com.crystalgui.fs.protocol.FsMessages.ChunkRequest;
import com.crystalgui.fs.protocol.FsMessages.ChunkResponse;
import com.crystalgui.fs.protocol.FsMessages.CreateProjectRequest;
import com.crystalgui.fs.protocol.FsMessages.EtagResponse;
import com.crystalgui.fs.protocol.FsMessages.HelloRequest;
import com.crystalgui.fs.protocol.FsMessages.MoveRequest;
import com.crystalgui.fs.protocol.FsMessages.PathRequest;
import com.crystalgui.fs.protocol.FsMessages.ProjectEntry;
import com.crystalgui.fs.protocol.FsMessages.ProjectsResponse;
import com.crystalgui.fs.protocol.FsMessages.ReadRequest;
import com.crystalgui.fs.protocol.FsMessages.ReadResponse;
import com.crystalgui.fs.protocol.FsMessages.StatResponse;
import com.crystalgui.fs.protocol.FsMessages.TrashListResponse;
import com.crystalgui.fs.protocol.FsMessages.WriteRequest;
import com.crystalgui.fs.protocol.FsMessages.TextJoinRequest;
import com.crystalgui.fs.protocol.FsMessages.TextJoinResponse;
import com.crystalgui.fs.protocol.FsMessages.TextPushRequest;
import com.crystalgui.fs.protocol.FsMessages.TextPushResponse;
import com.crystalgui.fs.protocol.FsMessages.TextLeaveRequest;
import static com.crystalgui.fs.protocol.FsMessages.TEXT_JOIN_REQUEST;
import static com.crystalgui.fs.protocol.FsMessages.TEXT_JOIN_RESPONSE;
import static com.crystalgui.fs.protocol.FsMessages.TEXT_PUSH_REQUEST;
import static com.crystalgui.fs.protocol.FsMessages.TEXT_PUSH_RESPONSE;
import static com.crystalgui.fs.protocol.FsMessages.TEXT_LEAVE_REQUEST;

import static com.crystalgui.fs.protocol.FsMessages.CAPABILITIES_NOTIFICATION;
import static com.crystalgui.fs.protocol.FsMessages.CHUNK_REQUEST;
import static com.crystalgui.fs.protocol.FsMessages.CHUNK_RESPONSE;
import static com.crystalgui.fs.protocol.FsMessages.CREATE_PROJECT_REQUEST;
import static com.crystalgui.fs.protocol.FsMessages.ETAG_RESPONSE;
import static com.crystalgui.fs.protocol.FsMessages.HELLO_REQUEST;
import static com.crystalgui.fs.protocol.FsMessages.MOVE_REQUEST;
import static com.crystalgui.fs.protocol.FsMessages.PATH_REQUEST;
import static com.crystalgui.fs.protocol.FsMessages.PROJECTS_RESPONSE;
import static com.crystalgui.fs.protocol.FsMessages.READ_REQUEST;
import static com.crystalgui.fs.protocol.FsMessages.READ_RESPONSE;
import static com.crystalgui.fs.protocol.FsMessages.STAT_RESPONSE;
import static com.crystalgui.fs.protocol.FsMessages.TRASH_LIST_RESPONSE;
import static com.crystalgui.fs.protocol.FsMessages.WRITE_REQUEST;

/**
 * <b>Every request, declared once</b> with what it takes and what it answers.
 *
 * <p>Both ends name the {@link FsMethod}, so neither can send or expect another shape. Notifications, which
 * answer nothing, are names only.</p>
 *
 * <p>Two shapes. A <b>request</b> is a question with an answer, and a client is refused if it may not
 * ask. A <b>notification</b> is the server telling a client something: one-way, costing no pending
 * entry and no timeout slot, with nothing to answer. {@code fs/changed}, {@code fs/presence} and
 * {@code fs/capabilities} are notifications — sent as requests they would each occupy a slot and a
 * timeout per watched file per change per peer.</p>
 */
public final class FsMethods {

    private FsMethods() {
    }

    // ── The greeting ────────────────────────────────────────────────────────────────────────────

    /**
     * <b>Request. First, before anything else.</b> Carries the protocol version and the server's own
     * facts: whether its filesystem folds case, what it will refuse as a file name, and the size
     * thresholds above which a document loses its services or becomes read-only.
     *
     * <p>Those were unknowable, so the client guessed or did without: case sensitivity was advertised
     * as a capability and read by nobody, and New File found out a name was reserved by making the
     * round trip and being refused.</p>
     */
    public static final FsMethod<HelloRequest, FsHello> HELLO =
            new FsMethod<>("fs/hello", HELLO_REQUEST, FsHello.CODEC);

    // ── Reading ─────────────────────────────────────────────────────────────────────────────────

    /** Request. Every project this actor may see. */
    public static final FsMethod<PathRequest, ProjectsResponse> PROJECTS =
            new FsMethod<>("fs/projects", PATH_REQUEST, PROJECTS_RESPONSE);

    /** Makes a project; answers its entry. */
    /** A folder of the server's own computer, listed as a project where it is. */
    public static final FsMethod<PathRequest, ProjectEntry> OPEN_FOLDER =
            new FsMethod<>("fs/openFolder", PATH_REQUEST, PROJECT);

    public static final FsMethod<CreateProjectRequest, ProjectEntry> CREATE_PROJECT =
            new FsMethod<>("fs/createProject", CREATE_PROJECT_REQUEST, PROJECT);

    /** Request. A file's metadata, with the etag a write must quote back. */
    public static final FsMethod<PathRequest, StatResponse> STAT =
            new FsMethod<>("fs/stat", PATH_REQUEST, STAT_RESPONSE);

    /**
     * Request. A file's bytes, or a transfer to pull them through.
     *
     * <p>Conditional: a client that quotes an etag it already holds is told the file is unchanged and
     * sent nothing, which is HTTP's {@code If-None-Match} and is what makes reopening a tab free.</p>
     */
    public static final FsMethod<ReadRequest, ReadResponse> READ =
            new FsMethod<>("fs/read", READ_REQUEST, READ_RESPONSE);

    /** Request. One window of a transfer. @see #READ */
    public static final FsMethod<ChunkRequest, ChunkResponse> READ_CHUNK =
            new FsMethod<>("fs/readChunk", CHUNK_REQUEST, CHUNK_RESPONSE);

    // ── Writing ─────────────────────────────────────────────────────────────────────────────────

    /** Request. Replaces a file, refusing if it moved since the quoted etag. */
    public static final FsMethod<WriteRequest, EtagResponse> WRITE =
            new FsMethod<>("fs/write", WRITE_REQUEST, ETAG_RESPONSE);

    /*
     * There is no `fs/writeDelta`. It was declared here -- "the same, expressed as a change set" --
     * and served by nobody, sent by nobody, and named in no plan step that had been done. A verb in
     * this file is a promise to whoever reads it, and one with neither a producer nor a consumer is
     * the same silence this vocabulary exists to remove. It belongs with plan/fs-remote-file.md's histogram
     * differ, which is what would produce the splices; until something can, the honest surface is the
     * one that does not mention it.
     */

    /** Request. Creates a file that must not already exist. */
    public static final FsMethod<WriteRequest, EtagResponse> CREATE =
            new FsMethod<>("fs/create", WRITE_REQUEST, ETAG_RESPONSE);

    /** Request. Creates a directory. */
    public static final FsMethod<PathRequest, EtagResponse> MKDIR =
            new FsMethod<>("fs/mkdir", PATH_REQUEST, ETAG_RESPONSE);

    /** Request. Moves a file to the trash, answering the id that can restore it. */
    public static final FsMethod<PathRequest, EtagResponse> DELETE =
            new FsMethod<>("fs/delete", PATH_REQUEST, ETAG_RESPONSE);

    /** Request. Moves or renames. */
    public static final FsMethod<MoveRequest, EtagResponse> RENAME =
            new FsMethod<>("fs/rename", MOVE_REQUEST, ETAG_RESPONSE);

    /** Request. Copies. */
    public static final FsMethod<MoveRequest, EtagResponse> COPY =
            new FsMethod<>("fs/copy", MOVE_REQUEST, ETAG_RESPONSE);

    // ── The trash ───────────────────────────────────────────────────────────────────────────────

    /** Request. What is in the trash. */
    public static final FsMethod<PathRequest, TrashListResponse> TRASH_LIST =
            new FsMethod<>("fs/trashList", PATH_REQUEST, TRASH_LIST_RESPONSE);

    /** Request. Puts one back. */
    public static final FsMethod<PathRequest, EtagResponse> RESTORE =
            new FsMethod<>("fs/restore", PATH_REQUEST, ETAG_RESPONSE);

    /** Request. Destroys one for good. */
    public static final FsMethod<PathRequest, EtagResponse> PURGE =
            new FsMethod<>("fs/purge", PATH_REQUEST, ETAG_RESPONSE);

    // ── Watching ────────────────────────────────────────────────────────────────────────────────

    /**
     * Request. Says this client has, or no longer has, unsaved changes to a path.
     *
     * <p><b>Dirtiness is the client's to report and nobody else's</b> — it is
     * {@code version != savedVersion} on a document only this client holds, so the server cannot
     * observe it and cannot infer it: a file with no writes coming is equally one nobody has touched
     * and one somebody has been typing in for ten minutes. Which is the whole question presence exists
     * to answer, and why "who has it open" alone is the weaker signal.</p>
     *
     * <p>{@code op} is {@code "dirty"} or empty, the same shape {@link #WATCH} uses for
     * {@code "recursive"}. A request rather than a notification because it is rare — once per
     * clean-to-dirty transition, never per keystroke — and a refusal is worth hearing.</p>
     */
    public static final FsMethod<PathRequest, EtagResponse> EDITING =
            new FsMethod<>("fs/editing", PATH_REQUEST, ETAG_RESPONSE);

    // ── What the server says without being asked ────────────────────────────────────────────────

    /** A project's tree, and every change to it until {@link #UNSUBSCRIBE}. */
    public static final FsMethod<SubscribeRequest, ProjectDelta> SUBSCRIBE =
            new FsMethod<>("fs/subscribe", SUBSCRIBE_REQUEST, PROJECT_DELTA);

    public static final FsMethod<PathRequest, EtagResponse> UNSUBSCRIBE =
            new FsMethod<>("fs/unsubscribe", PATH_REQUEST, ETAG_RESPONSE);

    /** {@code from} is the project's id and {@code to} its new name. */
    public static final FsMethod<MoveRequest, ProjectEntry> RENAME_PROJECT =
            new FsMethod<>("fs/renameProject", MOVE_REQUEST, PROJECT);

    public static final FsMethod<PathRequest, EtagResponse> DELETE_PROJECT =
            new FsMethod<>("fs/deleteProject", PATH_REQUEST, ETAG_RESPONSE);

    /** This client has a file open: others are shown it. */
    public static final FsMethod<PathRequest, EtagResponse> OPEN =
            new FsMethod<>("fs/open", PATH_REQUEST, ETAG_RESPONSE);

    public static final FsMethod<PathRequest, EtagResponse> CLOSE =
            new FsMethod<>("fs/close", PATH_REQUEST, ETAG_RESPONSE);

    public static final FsMethod<UploadChunk, EtagResponse> UPLOAD =
            new FsMethod<>("fs/upload", UPLOAD_CHUNK, ETAG_RESPONSE);

    /** Pushed to a subscriber: a {@code ProjectDelta}. */
    // ── Text edited together ────────────────────────────────────────────────────────────────────

    public static final FsMethod<TextJoinRequest, TextJoinResponse> TEXT_JOIN =
            new FsMethod<>("fs/textJoin", TEXT_JOIN_REQUEST, TEXT_JOIN_RESPONSE);

    public static final FsMethod<TextPushRequest, TextPushResponse> TEXT_PUSH =
            new FsMethod<>("fs/textPush", TEXT_PUSH_REQUEST, TEXT_PUSH_RESPONSE);

    public static final FsMethod<PathRequest, EtagResponse> TEXT_SAVE =
            new FsMethod<>("fs/textSave", PATH_REQUEST, ETAG_RESPONSE);

    public static final FsMethod<TextLeaveRequest, EtagResponse> TEXT_LEAVE =
            new FsMethod<>("fs/textLeave", TEXT_LEAVE_REQUEST, ETAG_RESPONSE);

    public static final FsMethod<TextCarets, EtagResponse> TEXT_CARETS_MOVED =
            new FsMethod<>("fs/textCarets", TEXT_CARETS, ETAG_RESPONSE);

    public static final String TEXT_STATE = "fs/textState";

    public static final String TEXT_PEER = "fs/textPeer";

    public static final String PROJECT_CHANGED = "fs/projectChanged";

    /** Pushed to whoever has asked for the projects: a {@code ProjectsResponse}. */
    public static final String PROJECTS_CHANGED = "fs/projectsChanged";

    /** <b>Notification.</b> Who else has this open, and who is editing it. */
    public static final String PRESENCE = "fs/presence";

    /** <b>Notification.</b> What this actor may now do, when that has changed. */
    public static final FsMethod<PathRequest, CapabilitiesNotification> CAPABILITIES =
            new FsMethod<>("fs/capabilities", PATH_REQUEST, CAPABILITIES_NOTIFICATION);
}
