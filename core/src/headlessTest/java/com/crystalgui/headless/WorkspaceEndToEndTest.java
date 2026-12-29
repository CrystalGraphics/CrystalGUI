package com.crystalgui.headless;

import com.crystalgui.fs.client.ProjectCatalog;
import com.crystalgui.fs.client.Project;
import com.crystalgui.fs.ContentHash;
import com.crystalgraphics.net.CgInMemoryTransport;
import com.crystalgraphics.net.protocol.CgProtocolConnection;
import com.crystalgraphics.net.protocol.CgProtocols;
import com.crystalgraphics.serialization.CgPlainOps;
import com.crystalgraphics.serialization.CgStateMap;
import com.crystalgraphics.job.reply.CgReply;
import com.crystalgraphics.job.reply.CgReplyError;
import com.crystalgraphics.job.reply.CgStream;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.client.ProjectCopy;
import com.crystalgui.fs.client.FileOperations;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.fs.project.ProjectInfo;
import com.crystalgui.fs.project.ProjectRegistry;
import com.crystalgui.fs.project.WorkspaceProject;
import com.crystalgui.fs.protocol.FsError;
import com.crystalgui.fs.protocol.FsHello;
import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.fs.protocol.FsMethods;
import com.crystalgui.fs.provider.CgFileEvent;
import com.crystalgui.fs.provider.InMemoryFileSystem;
import com.crystalgui.fs.server.FileLane;
import com.crystalgui.fs.server.ProjectManager;
import com.crystalgui.fs.server.WorkspaceActor;
import com.crystalgui.fs.server.WorkspaceBinding;
import com.crystalgui.fs.server.WorkspacePermission;
import com.crystalgui.fs.server.WorkspaceService;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * {@code plan/fs-rewrite.md} F4 — <b>the new client against the new binding, over a real transport.</b>
 *
 * <p>Both ends together, because a protocol tested from one side is a protocol tested against a mock
 * of the other. Everything asserted here is what a caller sees: a {@code CgReply} that settles, a
 * structured failure, a coalesced round trip, a batch that reports per item.</p>
 */
public class WorkspaceEndToEndTest {

    private static Resource file(String path) {
        return Resource.of(CgPath.parse("proj:" + path));
    }

    private static final Resource MAIN = file("src/Main.java");

    private CgInMemoryTransport<Object>[] link;
    private CgProtocolConnection<Object> serverSide;
    private CgProtocolConnection<Object> clientSide;
    private InMemoryFileSystem files;
    private WorkspaceService service;
    private ProjectManager hub;
    private WorkspaceBinding<Object> binding;
    private WorkspaceClient workspace;

    @Before
    public void setUp() {
        CgProtocols.resetForTesting();
        files = new InMemoryFileSystem()
                .seed("proj:src/Main.java", "class Main {}")
                .seed("proj:src/Other.java", "class Other {}")
                .seed("proj:README.md", "# hi");
        ProjectRegistry projects = new ProjectRegistry().register(() -> List.of(
                new WorkspaceProject(new ProjectInfo("proj", "Proj", List.of("src")),
                        Paths.get("/srv/proj"), List.of(".git", "*.class"))));
        service = new WorkspaceService(projects, files, WorkspacePermission.ALLOW_ALL);
        hub = new ProjectManager(service, FileLane.inline());

        link = CgInMemoryTransport.pair();
        serverSide = CgProtocols.open(link[0], CgPlainOps.INSTANCE, () -> { }, "alice");
        clientSide = CgProtocols.open(link[1], CgPlainOps.INSTANCE, () -> { }, null);

        binding = new WorkspaceBinding<>(service, hub, WorkspaceActor.LOCAL, "alice",
                CgPlainOps.INSTANCE);
        binding.installOn(serverSide);
        workspace = WorkspaceClient.of(clientSide);
        pump();
    }

    @After
    public void tearDown() {
        CgProtocols.resetForTesting();
    }

    private void pump() {
        for (int i = 0; i < 12; i++) {
            link[0].deliver();
            link[1].deliver();
            serverSide.tick();
            clientSide.tick();
        }
    }

    /** Drives one server tick's worth of watch notifications to the client. */
    private void notifyChanges(List<CgFileEvent> events) {
        hub.update(3f);
        pump();
    }

    // ── The greeting ────────────────────────────────────────────────────────────────────────────

    /** <b>D21.</b> The server's own facts, which the client used to guess at. */
    @Test
    public void theGreetingArrivesAndCarriesTheServersFacts() {
        FsHello hello = workspace.server();

        assertEquals(FsHello.VERSION, hello.protocolVersion());
        assertTrue("the in-memory provider is case-sensitive and says so", hello.caseSensitive());
        assertFalse("and a name this host would refuse is refused before the round trip",
                workspace.capabilities().isValidName("CON"));
        assertTrue(workspace.capabilities().isValidName("Main.java"));
    }

    @Test
    public void theSizeTiersComeFromTheServer() {
        assertEquals(FsHello.SizeTier.ORDINARY, workspace.capabilities().sizeTierOf(1024));
        assertEquals(FsHello.SizeTier.NO_SERVICES,
                workspace.capabilities().sizeTierOf(10L * 1024 * 1024));
    }

    // ── Reading ─────────────────────────────────────────────────────────────────────────────────

    @Test
    public void aReadAnswersTheBytesAndAnEtag() {
        CgReply<FsMessages.ReadResponse> reply = workspace.files().readResponse(MAIN);
        pump();

        assertNotNull(reply.result());
        assertArrayEquals("class Main {}".getBytes(StandardCharsets.UTF_8), reply.result().content());
        assertFalse(reply.result().etag().isEmpty());
    }

    /** <b>N18.</b> Two callers asking the same question while one is in flight are one round trip. */
    @Test
    public void twoReadsOfOneFileAreOneRoundTrip() {
        int before = serverSide.router().pendingRequests();
        CgReply<FsMessages.ReadResponse> first = workspace.files().readResponse(MAIN);
        CgReply<FsMessages.ReadResponse> second = workspace.files().readResponse(MAIN);

        assertSame("the second caller joins the first's question", first, second);
        pump();
        assertNotNull(first.result());
    }

    /** And two reads of DIFFERENT files are two, which is the counter-control. */
    @Test
    public void twoReadsOfTwoFilesAreTwo() {
        CgReply<FsMessages.ReadResponse> a = workspace.files().readResponse(MAIN);
        CgReply<FsMessages.ReadResponse> b = workspace.files().readResponse(file("README.md"));

        assertFalse(a == b);
        pump();
        assertArrayEquals("# hi".getBytes(StandardCharsets.UTF_8), b.result().content());
    }

    /** A conditional read that matches sends no bytes — HTTP's If-None-Match, reachable at last. */
    @Test
    public void aConditionalReadThatMatchesSendsNothing() {
        CgReply<FsMessages.ReadResponse> first = workspace.files().readResponse(MAIN);
        pump();
        String etag = first.result().etag();

        CgReply<FsMessages.ReadResponse> again = workspace.files().readResponse(MAIN, etag);
        pump();

        assertTrue(again.result().unchanged());
        assertEquals(0, again.result().content().length);
    }

    /** A file above the inline limit is pulled through as a stream, chunk by chunk. */
    @Test
    public void aLargeFileArrivesAsAStreamOfChunks() {
        StringBuilder big = new StringBuilder();
        while (big.length() < WorkspaceBinding.INLINE_LIMIT + 5000) big.append("0123456789");
        files.seed("proj:big.txt", big.toString());

        List<byte[]> chunks = new ArrayList<>();
        CgStream<byte[]> stream = workspace.files().readStream(file("big.txt")).onPartial(chunks::add);
        pump();

        assertTrue("it did not arrive in one message", chunks.size() > 1);
        assertNotNull("and it settled", stream.result());
        int total = 0;
        for (byte[] chunk : chunks) total += chunk.length;
        assertEquals(big.length(), total);
    }

    /**
     * <b>...and {@code WorkspaceClient.read} gives every byte of it, not the empty inline field.</b>
     *
     * <p>The tier above the protocol, which is where this went wrong. {@code fs/read} answers inline or
     * with a TRANSFER, and which one is the server's decision against its own limit — so a caller that
     * reads {@code content} and stops is correct for every small file and silently wrong for a large
     * one. It read {@code ReadResponse::content} and stopped: a file over 256 KB opened as an EMPTY
     * document, marked CLEAN, and the first save wrote that emptiness over it.</p>
     *
     * <p>The test above proves the chunks arrive; this proves the one caller every document goes
     * through actually joins them. Nothing between the two was checking.</p>
     */
    @Test
    public void aLargeFileIsReadWholeByTheOneCallerDocumentsUse() {
        StringBuilder big = new StringBuilder();
        while (big.length() < WorkspaceBinding.INLINE_LIMIT + 5000) big.append("0123456789");
        files.seed("proj:big.txt", big.toString());

        CgReply<FileOperations.Content> reply = workspace.read(file("big.txt"));
        pump();

        assertNotNull("the read settled", reply.result());
        assertEquals("every byte, not the empty inline field",
                big.length(), reply.result().bytes().length);
    }

    /** Over the inline limit the bytes go ahead as an upload, and a create has to take them from there. */
    @Test
    public void aLargeNewFileIsCreatedWhole() {
        byte[] big = bigText().getBytes(StandardCharsets.UTF_8);

        workspace.files().create(file("new.gif"), big);
        for (int i = 0; i < 12; i++) pump();

        assertArrayEquals(big, files.read(CgPath.parse("proj:new.gif")));
    }

    /**
     * <b>A copy is one message, and the bytes never leave the server.</b>
     *
     * <p>It was a read and a create here, so a 40 MB file made a 40 MB round trip in each direction to
     * end up beside itself — and it inherited the transfer truncation whole, creating the destination
     * EMPTY and reporting success. The count is the assertion that separates the two: a read-and-create
     * of a file this size is the read, five chunk pulls and an upload.</p>
     */
    @Test
    public void aCopyIsOneMessageAndTheBytesNeverCrossTheWire() {
        String big = bigText();
        files.seed("proj:big.txt", big);
        link[1].clearSent();

        workspace.files().copy(file("big.txt"), file("copy.txt"));
        for (int i = 0; i < 6; i++) pump();

        assertEquals("every byte, on the server",
                big.length(), files.read(CgPath.parse("proj:copy.txt")).length);
        assertEquals("one request, carrying two paths: " + link[1].sent(),
                1, link[1].sent().size());
    }

    /**
     * <b>...and a DIRECTORY can be copied at all</b>, which is what a client-side read could never do.
     *
     * <p>A read of a directory is an error, so the explorer's copy-drop silently did nothing for every
     * folder dropped on it — the operation ran, failed, and was reported by nobody.</p>
     */
    @Test
    public void aDirectoryIsCopiedWhole() {
        files.seed("proj:src/a/one.txt", "1");
        files.seed("proj:src/a/deep/two.txt", "2");

        workspace.files().copy(file("src/a"), file("src/b"));
        pump();

        assertEquals("1", new String(files.read(CgPath.parse("proj:src/b/one.txt")),
                StandardCharsets.UTF_8));
        assertEquals("the whole subtree, not one level",
                "2", new String(files.read(CgPath.parse("proj:src/b/deep/two.txt")),
                        StandardCharsets.UTF_8));
    }

    /** Into its own subtree is the one shape that would not terminate. */
    @Test
    public void copyingADirectoryIntoItselfIsRefused() {
        files.seed("proj:src/a/one.txt", "1");

        List<CgReplyError> errors = new ArrayList<>();
        workspace.files().copy(file("src/a"), file("src/a/inner")).onError(errors::add);
        pump();

        assertFalse("it was refused", errors.isEmpty());
        assertEquals(FsError.INVALID_PATH, errors.get(0).code());
    }

    // ── The trash ───────────────────────────────────────────────────────────────────────────────

    /**
     * <b>What is in the trash can be asked for.</b>
     *
     * <p>{@code fs/trashList} and {@code fs/purge} were declared in the vocabulary and served by
     * nobody, and {@code WorkspaceService} implemented both — so the only recoverable deletions were
     * the ones a client still held a receipt for. Everything deleted before this session was on the
     * server's disk, kept, and unreachable by any route.</p>
     */
    @Test
    public void theTrashListsWhatWasDeleted() {
        workspace.files().delete(MAIN);
        pump();

        CgReply<List<FsMessages.TrashEntry>> reply = workspace.files().trash(file("src"));
        pump();

        assertNotNull("it answered: " + reply.error(), reply.result());
        assertEquals(1, reply.result().size());
        assertEquals("proj:src/Main.java", reply.result().get(0).path());
        assertTrue("and says how big it was", reply.result().get(0).size() > 0);
    }

    /** ...and purging one destroys it, so a restore afterwards has nothing to redeem. */
    @Test
    public void purgingATrashedEntryDestroysIt() {
        CgReply<String> deleted = workspace.files().delete(MAIN);
        pump();
        String trashId = deleted.result();

        workspace.files().purge(trashId);
        pump();

        CgReply<List<FsMessages.TrashEntry>> after = workspace.files().trash(file("src"));
        pump();
        assertEquals("nothing left to recover", 0, after.result().size());

        List<CgReplyError> errors = new ArrayList<>();
        workspace.files().restore(trashId).onError(errors::add);
        pump();
        assertFalse("and the receipt no longer redeems", errors.isEmpty());
    }

    /** A purge of an id nobody issued is a refusal, never a quiet success. */
    @Test
    public void purgingSomethingThatIsNotThereSaysSo() {
        List<CgReplyError> errors = new ArrayList<>();
        workspace.files().purge("trash-nope").onError(errors::add);
        pump();

        assertFalse(errors.isEmpty());
        assertEquals(FsError.NOT_FOUND, errors.get(0).code());
    }

    /** Pieces are asked for ahead, so 5 MB is not 80 round trips, and they still join up in order. */
    @Test
    public void aBigFileIsReadSeveralPiecesAtATime() {
        StringBuilder big = new StringBuilder();
        for (int i = 0; big.length() < 5 * 1024 * 1024; i++) big.append(i).append(' ');
        files.seed("proj:film.txt", big.toString());

        CgReply<FileOperations.Content> read = workspace.files().readWhole(file("film.txt"));
        int pumps = 0;
        while (!read.isDone() && pumps < 200) {
            pump();
            pumps++;
        }
        assertNotNull("it settled: " + read.error(), read.result());
        assertEquals(big.toString(), new String(read.result().bytes(), StandardCharsets.UTF_8));
        assertTrue("in " + pumps + " pumps", pumps <= 3);
    }

    /**
     * <b>Two readers of one large file are one transfer.</b>
     *
     * <p>Not only a saving. A transfer id is handed out once and the server destroys it when a pull
     * reaches EOF, so two readers sharing one coalesced {@code readResponse} would pull the same id and
     * whichever finished first would take it out from under the other — the second settling with
     * {@code no such transfer} on a file that is perfectly readable. Two panes restoring one large file
     * is exactly that, which is why {@code readWhole} coalesces rather than leaving it to callers.</p>
     */
    @Test
    public void twoWholeReadsOfOneLargeFileAreOneTransfer() {
        String big = bigText();
        files.seed("proj:big.txt", big);

        CgReply<FileOperations.Content> first = workspace.files().readWhole(file("big.txt"));
        CgReply<FileOperations.Content> second = workspace.files().readWhole(file("big.txt"));
        assertSame("the second reader joins the first's transfer", first, second);
        for (int i = 0; i < 6; i++) pump();

        assertNotNull("it settled: " + first.error(), first.result());
        assertEquals(big.length(), first.result().bytes().length);
    }

    /** ...and a later read is a NEW one, which is the counter-control for the coalescing above. */
    @Test
    public void aWholeReadAfterTheFirstSettlesIsAFreshOne() {
        files.seed("proj:big.txt", bigText());

        CgReply<FileOperations.Content> first = workspace.files().readWhole(file("big.txt"));
        for (int i = 0; i < 6; i++) pump();
        CgReply<FileOperations.Content> later = workspace.files().readWhole(file("big.txt"));

        assertNotSame("a settled read is not answered again", first, later);
    }

    /** Comfortably over the server's inline limit, so it is answered as a transfer. */
    private static String bigText() {
        StringBuilder big = new StringBuilder();
        while (big.length() < WorkspaceBinding.INLINE_LIMIT + 5000) big.append("0123456789");
        return big.toString();
    }

    /** Far past one message, so it goes up in pieces and comes down in pieces. */
    @Test
    public void aFileLargerThanOneMessageSavesAndReadsBack() {
        byte[] large = new byte[12 * 1024 * 1024];
        for (int i = 0; i < large.length; i++) large[i] = (byte) (i * 31 + (i >> 16));

        CgReply<String> saved = workspace.files().write(file("src/Main.java"), large, null);
        for (int i = 0; i < 100 && !saved.isDone(); i++) pump();
        assertNotNull("refused: " + saved.error(), saved.result());
        assertEquals(ContentHash.of(large), saved.result());

        CgReply<FileOperations.Content> read = workspace.files().readWhole(file("src/Main.java"));
        for (int i = 0; i < 100 && !read.isDone(); i++) pump();
        assertArrayEquals(large, read.result().bytes());
    }

    @Test
    public void aCatalogKeepsOneObjectPerProject() {
        ProjectCatalog catalog = new ProjectCatalog();
        catalog.add(workspace);
        pump();
        Project first = catalog.find("server", "proj");
        assertNotNull(first);

        workspace.onDidChangeProjects.emit();
        pump();
        assertSame(first, catalog.find("server", "proj"));
    }

    @Test
    public void aProjectCopyListsItsEntries() {
        CgReply<ProjectCopy> reply = workspace.follow("proj");
        pump();

        List<String> names = new ArrayList<>();
        for (FsMessages.TreeEntry entry : reply.result().children("src")) names.add(entry.path());
        assertTrue(names.contains("src/Main.java"));
        assertTrue(names.contains("src/Other.java"));
    }

    /** <b>D22.</b> The ignore rules travel, so the client's crawl can agree with the server. */
    @Test
    public void theProjectsIgnoreRulesReachTheClient() {
        CgReply<List<FsMessages.ProjectEntry>> reply = workspace.projects();
        pump();

        FsMessages.ProjectEntry project = reply.result().get(0);
        assertEquals(List.of(".git", "*.class"), project.excludes());
        assertEquals(List.of("src"), project.sourceRoots());
    }

    // ── Writing ─────────────────────────────────────────────────────────────────────────────────

    @Test
    public void aWriteAnswersTheNewEtag() {
        CgReply<FsMessages.ReadResponse> read = workspace.files().readResponse(MAIN);
        pump();

        CgReply<String> write = workspace.files()
                .write(MAIN, "changed".getBytes(StandardCharsets.UTF_8), read.result().etag());
        pump();

        assertNotNull(write.result());
        assertFalse(write.result().isEmpty());
        assertEquals("changed", new String(files.read(CgPath.parse("proj:src/Main.java")),
                StandardCharsets.UTF_8));
    }

    /**
     * <b>N17.</b> A conflict is structured, and it carries the etag the file actually holds — which is
     * the only thing that makes it resolvable rather than merely reported.
     */
    @Test
    public void aConflictIsStructuredAndCarriesTheActualEtag() {
        CgReply<FsMessages.ReadResponse> read = workspace.files().readResponse(MAIN);
        pump();
        String stale = read.result().etag();
        service.write(WorkspaceActor.LOCAL, CgPath.parse("proj:src/Main.java"),
                "somebody else".getBytes(StandardCharsets.UTF_8), null);

        List<CgReplyError> errors = new ArrayList<>();
        workspace.files().write(MAIN, "mine".getBytes(StandardCharsets.UTF_8), stale)
                .onError(errors::add);
        pump();

        assertEquals(1, errors.size());
        assertEquals(FsError.CONFLICT, errors.get(0).code());
        assertTrue(errors.get(0).is(FsError.CONFLICT));
        assertNotNull("and the etag as a FIELD, not inside a sentence",
                FsError.actualEtag(errors.get(0)));
    }

    /** A name the host would refuse is refused, and audited as a refusal. */
    @Test
    public void aReservedNameIsRefused() {
        List<CgReplyError> errors = new ArrayList<>();
        workspace.files().create(file("CON"), "x".getBytes(StandardCharsets.UTF_8))
                .onError(errors::add);
        pump();

        assertEquals(1, errors.size());
        assertEquals(FsError.INVALID_PATH, errors.get(0).code());
    }

    /** <b>D17.</b> A save and a reload of one file must never interleave. */
    @Test
    public void twoOperationsOnOneResourceAreSerialised() {
        CgReply<FsMessages.ReadResponse> read = workspace.files().readResponse(MAIN);
        pump();
        String etag = read.result().etag();

        List<String> order = new ArrayList<>();
        workspace.files().write(MAIN, "first".getBytes(StandardCharsets.UTF_8), etag)
                .then(ok -> order.add("first"));
        // Unconditional, because the first write moved the etag -- which is exactly why the second must
        // not start until the first has finished.
        workspace.files().write(MAIN, "second".getBytes(StandardCharsets.UTF_8), null)
                .then(ok -> order.add("second"));
        pump();

        assertEquals(List.of("first", "second"), order);
        assertEquals("second", new String(files.read(CgPath.parse("proj:src/Main.java")),
                StandardCharsets.UTF_8));
    }

    // ── Batches ─────────────────────────────────────────────────────────────────────────────────

    /** A batch settles when its members do, and reports failures per item rather than as one. */
    @Test
    public void aBatchReportsPerItemAndDoesNotFailWholesale() {
        CgReply<FileOperations.BatchResult> batch = workspace.files().batch("Create three", work -> {
            work.create(file("a.txt"), "a".getBytes(StandardCharsets.UTF_8));
            work.create(file("b.txt"), "b".getBytes(StandardCharsets.UTF_8));
            // Already there: this one must fail without taking the other two with it.
            work.create(file("README.md"), "clobber".getBytes(StandardCharsets.UTF_8));
        });
        pump();

        FileOperations.BatchResult result = batch.result();
        assertNotNull("the batch settled", result);
        assertEquals(2, result.succeeded());
        assertEquals(1, result.failures().size());
        assertEquals(file("README.md"), result.failures().get(0).resource());
        assertFalse(result.isCompletelySuccessful());
        assertEquals("and the two that worked stayed done", "a",
                new String(files.read(CgPath.parse("proj:a.txt")), StandardCharsets.UTF_8));
    }

    // ── Watching ────────────────────────────────────────────────────────────────────────────────

    /** A folder watch, which the old client could not express at all. */
    @Test
    public void aFolderWatchDeliversABatchOfChanges() {
        List<List<FsMessages.FileChange>> batches = new ArrayList<>();
        WorkspaceClient.Watch watch = workspace.watch(file("src"), false);
        watch.onChanged.connect(batches::add);
        pump();

        service.write(WorkspaceActor.LOCAL, CgPath.parse("proj:src/Main.java"),
                "changed".getBytes(StandardCharsets.UTF_8), null);
        service.write(WorkspaceActor.LOCAL, CgPath.parse("proj:src/Other.java"),
                "also changed".getBytes(StandardCharsets.UTF_8), null);
        notifyChanges(List.of(
                CgFileEvent.of(CgFileEvent.Kind.MODIFIED, CgPath.parse("proj:src/Main.java")),
                CgFileEvent.of(CgFileEvent.Kind.MODIFIED, CgPath.parse("proj:src/Other.java"))));

        assertEquals("one batch, not one call per file", 1, batches.size());
        assertEquals(2, batches.get(0).size());
    }

    /** <b>N16.</b> Two subscribers, and the second does not evict the first. */
    @Test
    public void twoSubscribersBothHear() {
        int[] first = {0};
        int[] second = {0};
        WorkspaceClient.Watch watch = workspace.watch(MAIN, false);
        watch.onChanged.connect(changes -> first[0]++);
        watch.onChanged.connect(changes -> second[0]++);
        pump();

        service.write(WorkspaceActor.LOCAL, CgPath.parse("proj:src/Main.java"),
                "changed".getBytes(StandardCharsets.UTF_8), null);
        notifyChanges(List.of(CgFileEvent.of(CgFileEvent.Kind.MODIFIED,
                CgPath.parse("proj:src/Main.java"))));

        assertEquals(1, first[0]);
        assertEquals("a second subscriber must not silently evict the first", 1, second[0]);
    }

    /** Two consumers of one folder cost one subscription, and the last release unwatches. */
    @Test
    public void aWatchIsSharedAndReleasedByItsLastHolder() {
        WorkspaceClient.Watch one = workspace.watch(file("src"), false);
        WorkspaceClient.Watch two = workspace.watch(file("src"), false);
        pump();
        assertSame(one, two);
        assertEquals(1, openPaths());

        one.dispose();
        pump();
        assertEquals("one holder left", 1, openPaths());

        two.dispose();
        pump();
        assertEquals(0, openPaths());
    }

    // ── Failures ────────────────────────────────────────────────────────────────────────────────

    @Test
    public void aMissingFileIsNotFound() {
        List<CgReplyError> errors = new ArrayList<>();
        workspace.files().readResponse(file("nope.txt")).onError(errors::add);
        pump();

        assertEquals(FsError.NOT_FOUND, errors.get(0).code());
    }

    @Test
    public void aFailedReadCarriesNoValue() {
        CgReply<FsMessages.ReadResponse> reply = workspace.files().readResponse(file("nope.txt"));
        pump();

        assertNull(reply.result());
        assertNotNull(reply.error());
    }
    /** What the client says it has open, which the others are shown. */
    private int openPaths() {
        return service.presence().pathsOpenBy(WorkspaceActor.LOCAL).size();
    }

}
