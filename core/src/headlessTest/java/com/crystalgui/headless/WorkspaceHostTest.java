package com.crystalgui.headless;

import java.util.stream.Collectors;
import java.util.ArrayList;
import com.crystalgraphics.serialization.CgStateMap;
import com.crystalgui.fs.protocol.FsMethods;
import com.crystalgui.fs.protocol.FsMessages.ProjectDelta;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.annotation.Nullable;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import com.crystalgraphics.net.CgInMemoryTransport;
import com.crystalgraphics.net.protocol.CgProtocolConnection;
import com.crystalgraphics.net.protocol.CgProtocols;
import com.crystalgraphics.serialization.CgPlainOps;
import com.crystalgraphics.util.io.CgIO;
import com.crystalgraphics.job.reply.CgReply;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.client.ProjectCopy;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.fs.protocol.ScriptingMode;
import com.crystalgui.fs.server.FileLane;
import com.crystalgui.fs.server.WorkspaceActor;
import com.crystalgui.fs.server.WorkspaceHost;
import com.crystalgui.fs.server.WorkspaceOperation;
import com.crystalgui.fs.protocol.FsError;
import com.crystalgui.fs.server.WorkspacePermission;
import com.crystalgui.fs.server.WorkspaceService;

import java.util.List;

/**
 * <b>A server serving its workspace, with no game around it.</b>
 *
 * <p>All of this ran inside the 1.7.10 loader until W3, which meant the only way to exercise it was to
 * boot Minecraft: {@code serverSmoke} asserts that the stack came up, and nothing anywhere asserted that
 * a client on the other end of a real connection can actually list what the server is serving. This is
 * that, and it is the point of the move — the per-connection binding, the shared watcher and the fan-out
 * are the same on any host with a socket, so they belong somewhere a test can reach them.</p>
 *
 * <p>The three things a platform genuinely answers are the three this fixture supplies: a directory, a
 * permission, and who a peer is.</p>
 */
public class WorkspaceHostTest {

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    private static final String PROJECT = "workspace";

    private CgInMemoryTransport<Object>[] link;
    private CgProtocolConnection<Object> serverEnd;
    private CgProtocolConnection<Object> clientEnd;
    private WorkspaceHost host;

    @Before
    public void openTheWire() {
        CgProtocols.resetForTesting();
    }

    @After
    public void closeTheWire() {
        if (host != null) host.reset();
        CgProtocols.resetForTesting();
    }

    /** What it serves is loaded by name in this process, for as long as it serves it. */
    @Test
    public void theProjectsResourcesAreLoadedByItsName() throws IOException {
        Path projects = folder.getRoot().toPath(), root = projects.resolve(PROJECT);
        Path sheet = root.resolve("src/main/resources/ui/styles/orrery.css");
        Files.createDirectories(sheet.getParent());
        Files.write(sheet, "a {}".getBytes(StandardCharsets.UTF_8));
        Files.write(root.resolve("notes.txt"), "a draft".getBytes(StandardCharsets.UTF_8));
        host = new WorkspaceHost(hostOver(projects));
        assertNull("not served yet", CgIO.loadSource("@workspace:ui/styles/orrery.css"));
        host.service();
        assertEquals("a {}", CgIO.loadSource("@workspace:ui/styles/orrery.css"));
        assertNull("only its resources", CgIO.loadSource("@workspace:../../../notes.txt"));
        assertNull("a mod's name is not a project's", CgIO.loadSource("workspace:ui/styles/orrery.css"));

        // Another host of the same id takes the name, and the first one going leaves it alone
        Path other = folder.newFolder("other").toPath();
        Files.createDirectories(other.resolve(PROJECT));
        WorkspaceHost second = new WorkspaceHost(hostOver(other));
        second.service();
        host.reset();
        assertEquals(other.resolve(PROJECT).resolve("src/main/resources"), CgIO.mounts().get("@workspace"));
        second.reset();
        assertNull(CgIO.mounts().get("@workspace"));
    }

    private WorkspacePermission permission = WorkspacePermission.ALLOW_ALL;

    /** What a host says about running this workspace's files. @see WorkspaceHost.Host#scripting */
    private WorkspaceService.ScriptingPolicy scripting = WorkspaceService.ScriptingPolicy.LIVE;

    /** What only a platform can answer, answered by a temporary directory and a fixed name. */
    private WorkspaceHost.Host hostOver(Path root) {
        return new WorkspaceHost.Host() {
            @Override
            public FileLane files() {
                return FileLane.inline();
            }

            @Override
            @Nullable
            public Path root() {
                return root;
            }

            @Override
            public WorkspacePermission permission() {
                return permission;
            }

            @Override
            public WorkspaceService.ScriptingPolicy scripting() {
                return scripting;
            }

            @Override
            public WorkspaceActor actorFor(Object peer) {
                return () -> String.valueOf(peer);
            }
        };
    }

    private void serve(Path root) {
        host = new WorkspaceHost(hostOver(root));
        host.contribute();

        link = CgInMemoryTransport.pair();
        // A PEER, because that is what makes this the server end: CgProtocols.server only binds where
        // there is one, which is how a single-player process avoids serving itself from its client end.
        serverEnd = CgProtocols.open(link[0], CgPlainOps.INSTANCE, () -> { }, "peer");
        clientEnd = CgProtocols.open(link[1], CgPlainOps.INSTANCE, () -> { }, null);
    }

    /** A projects folder holding {@link #PROJECT}. */
    private Path oneProject() throws IOException {
        Path root = folder.getRoot().toPath().resolve("crystalgui/projects");
        Files.createDirectories(root.resolve(PROJECT));
        return root;
    }

    private void pump() {
        for (int i = 0; i < 8; i++) {
            link[0].deliver();
            link[1].deliver();
            serverEnd.tick();
            clientEnd.tick();
        }
    }

    @Test
    public void aClientListsWhatTheServerIsServing() throws IOException {
        Path root = folder.getRoot().toPath().resolve("crystalgui/projects");
        Files.createDirectories(root.resolve(PROJECT));
        Files.write(root.resolve(PROJECT).resolve("README.md"), "# Here".getBytes(StandardCharsets.UTF_8));
        serve(root);

        WorkspaceClient workspace = WorkspaceClient.over(clientEnd::call, clientEnd::onNotify, CgPlainOps.INSTANCE);
        CgReply<List<FsMessages.ProjectEntry>> projects = workspace.projects();
        pump();

        assertNotNull("the project listing failed: " + projects.error(), projects.result());
        assertEquals("one project, the one this host serves", 1, projects.result().size());
        assertEquals(PROJECT, projects.result().get(0).id());

        CgReply<ProjectCopy> listing = workspace.follow(PROJECT);
        pump();
        assertNotNull("the directory listing failed: " + listing.error(), listing.result());
        assertTrue("the README is there and the client can see it",
                listing.result().all().stream().anyMatch(e -> e.path().equals("README.md")));
    }

    /** A new world has no project: the editor asks for one. */
    @Test
    public void nothingIsMadeUntilSomebodyAsks() throws IOException {
        Path projects = folder.getRoot().toPath();
        serve(projects);
        WorkspaceClient workspace = WorkspaceClient.over(clientEnd::call, clientEnd::onNotify, CgPlainOps.INSTANCE);

        CgReply<List<FsMessages.ProjectEntry>> listed = workspace.projects();
        pump();
        assertTrue(listed.result().isEmpty());
        assertFalse(Files.exists(projects.resolve(PROJECT)));
    }

    @Test
    public void aClientMakesAProjectAndSeesIt() throws IOException {
        Path projects = folder.getRoot().toPath();
        Files.createDirectories(projects.resolve("older"));
        serve(projects);
        WorkspaceClient workspace = WorkspaceClient.over(clientEnd::call, clientEnd::onNotify, CgPlainOps.INSTANCE);

        CgReply<FsMessages.ProjectEntry> made = workspace.createProject("Quest Board", true, false);
        pump();
        assertNotNull("refused: " + made.error(), made.result());
        assertEquals("quest-board", made.result().id());
        assertEquals("Quest Board", made.result().displayName());
        assertTrue(Files.isDirectory(projects.resolve("quest-board/src/main/java")));
        assertTrue(Files.isDirectory(projects.resolve("quest-board/src/main/resources")));
        assertFalse(Files.exists(projects.resolve("quest-board/src/main/js")));

        CgReply<List<FsMessages.ProjectEntry>> listed = workspace.projects();
        pump();
        assertEquals("the folder that was there, and the new one", 2, listed.result().size());
        assertFalse("nothing is seeded beside them", Files.exists(projects.resolve(PROJECT)));

        CgReply<FsMessages.ProjectEntry> taken = workspace.createProject("quest board", false, false);
        CgReply<FsMessages.ProjectEntry> nameless = workspace.createProject(" .. ", false, false);
        pump();
        assertEquals(FsError.ALREADY_EXISTS, taken.error().code());
        assertEquals(FsError.INVALID_PATH, nameless.error().code());
    }

    @Test
    public void aCopiedProjectHasItsFilesAndItsOwnNameAndColour() throws IOException {
        Path projects = folder.getRoot().toPath();
        Files.createDirectories(projects.resolve("older/.crystal"));
        Files.write(projects.resolve("older/notes.txt"), new byte[] {1});
        Files.write(projects.resolve("older/.crystal/icon.png"), new byte[] {2});
        Files.write(projects.resolve("older/.crystal/project.json"), "{\"name\":\"Older\",\"color\":1}".getBytes("UTF-8"));
        serve(projects);
        WorkspaceClient workspace = WorkspaceClient.over(clientEnd::call, clientEnd::onNotify, CgPlainOps.INSTANCE);

        CgReply<FsMessages.ProjectEntry> made = workspace.createProject(
                new FsMessages.CreateProjectRequest("Newer", false, false).copyOf("older", false).color(4));
        CgReply<FsMessages.ProjectEntry> missing = workspace.createProject(
                new FsMessages.CreateProjectRequest("Third", false, false).copyOf("nowhere", true));
        pump();

        assertNotNull("refused: " + made.error(), made.result());
        assertEquals("Newer", made.result().displayName());
        assertEquals(4, made.result().color());
        assertTrue(Files.exists(projects.resolve("newer/notes.txt")));
        assertFalse(Files.exists(projects.resolve("newer/.crystal/icon.png")));
        assertEquals(FsError.NOT_FOUND, missing.error().code());
        assertFalse(Files.exists(projects.resolve("third")));
    }

    @Test
    public void aSubscriberGetsTheTreeOnceAndThenOnlyWhatChanges() throws Exception {
        Path projects = folder.getRoot().toPath();
        Path notes = projects.resolve("notes");
        Files.createDirectories(notes.resolve("docs"));
        Files.write(notes.resolve("docs/a.txt"), "one".getBytes(StandardCharsets.UTF_8));
        serve(projects);
        List<ProjectDelta> pushed = new ArrayList<>();
        clientEnd.onNotify(FsMethods.PROJECT_CHANGED,
                args -> pushed.add(FsMessages.PROJECT_DELTA.decode(CgPlainOps.INSTANCE, args.encode())));

        ProjectDelta first = subscribe("notes", "", 0);
        assertTrue(first.full());
        assertEquals(List.of("docs", "docs/a.txt"), paths(first));
        ProjectDelta again = subscribe("notes", first.epoch(), first.revision());
        assertTrue("nothing to send", !again.full() && again.entries().isEmpty() && again.removed().isEmpty());

        // Written by something else: no request says so
        Files.write(notes.resolve("docs/b.txt"), "two".getBytes(StandardCharsets.UTF_8));
        Files.delete(notes.resolve("docs/a.txt"));
        for (int i = 0; i < 200 && (pushed.isEmpty() || !gone(pushed, "docs/a.txt")); i++) {
            Thread.sleep(20);
            host.tick(0.3f);
            pump();
        }
        assertTrue("never told: " + pushed, gone(pushed, "docs/a.txt"));
        assertTrue(pushed.stream().noneMatch(ProjectDelta::full));
        assertTrue(pushed.stream().flatMap(delta -> delta.entries().stream())
                .anyMatch(entry -> entry.path().equals("docs/b.txt") && !entry.hash().isEmpty()));
        assertTrue("revisions only rise", pushed.get(0).revision() > first.revision());
    }

    private ProjectDelta subscribe(String project, String epoch, long since) {
        ProjectDelta[] reply = new ProjectDelta[1];
        clientEnd.call(FsMethods.SUBSCRIBE.name(), new CgStateMap<>(CgPlainOps.INSTANCE,
                        FsMessages.SUBSCRIBE_REQUEST.encode(CgPlainOps.INSTANCE,
                                new FsMessages.SubscribeRequest(project, epoch, since))),
                ok -> reply[0] = FsMessages.PROJECT_DELTA.decode(CgPlainOps.INSTANCE, ok.encode()),
                error -> { throw new AssertionError(error); });
        pump();
        assertNotNull("no tree", reply[0]);
        return reply[0];
    }

    private static boolean gone(List<ProjectDelta> pushed, String path) {
        return pushed.stream().flatMap(delta -> delta.removed().stream()).anyMatch(r -> r.path().equals(path));
    }

    private static List<String> paths(ProjectDelta delta) {
        return delta.entries().stream().map(FsMessages.TreeEntry::path).collect(Collectors.toList());
    }

    @Test
    public void someoneWhoMayNotWriteCannotMakeAProject() throws IOException {
        permission = (actor, project, path, operation) -> operation == WorkspaceOperation.READ;
        Path projects = folder.getRoot().toPath();
        serve(projects);
        WorkspaceClient workspace = WorkspaceClient.over(clientEnd::call, clientEnd::onNotify, CgPlainOps.INSTANCE);

        CgReply<FsMessages.ProjectEntry> refused = workspace.createProject("Quest Board", false, false);
        pump();
        assertEquals(FsError.NOT_PERMITTED, refused.error().code());
        assertFalse(Files.exists(projects.resolve("quest-board")));
    }

    /**
     * <b>No root, no binding — and no exception.</b>
     *
     * <p>A connection can arrive before there is anywhere to serve: on 1.7.10 the root is inside the
     * world directory and the mod contributes long before a world loads. Which is why the root is asked
     * per connection rather than once, and why answering null has to be an ordinary state rather than a
     * failure — the alternative is a host that must not contribute until something it does not control
     * has happened.</p>
     */
    @Test
    public void aConnectionBeforeThereIsAnywhereToServeIsSimplyNotBound() {
        host = new WorkspaceHost(hostOver(null));
        host.contribute();

        link = CgInMemoryTransport.pair();
        serverEnd = CgProtocols.open(link[0], CgPlainOps.INSTANCE, () -> { }, "peer");
        clientEnd = CgProtocols.open(link[1], CgPlainOps.INSTANCE, () -> { }, null);
        pump();

        assertEquals("nothing was bound", 0, host.boundPeerCount());
    }

    /** A peer that goes takes its binding with it, or the maps grow for the life of the server. */
    @Test
    public void aForgottenPeerIsUnbound() throws IOException {
        serve(folder.getRoot().toPath().resolve("crystalgui/workspace"));
        pump();

        assertEquals("the peer bound", 1, host.boundPeerCount());
        host.forget("peer");
        assertEquals("and is gone", 0, host.boundPeerCount());
    }

    /**
     * <b>A server says whether its files may be run in a client's JVM, and the client hears it.</b>
     *
     * <p>The Run command compiles the buffer in front and executes it in the CLIENT's process. On a
     * dedicated server that is a live scripting environment inside every player's game, reachable from
     * any project they can edit — so whether it exists is the server's to say, and it says it on the
     * same notification that carries "may read" and "may write".</p>
     *
     * <p>The default is deliberately the permissive one: an in-process workspace and a single-player
     * world are the player's own machine, and every host that predates the question meant exactly
     * that.</p>
     */
    @Test
    public void aServerSaysWhetherItsFilesMayBeRunInAClientsJvm() throws IOException {
        scripting = WorkspaceService.ScriptingPolicy.AUTHORIZED_ONLY;
        serve(oneProject());

        WorkspaceClient workspace = WorkspaceClient.over(clientEnd::call, clientEnd::onNotify, CgPlainOps.INSTANCE);
        workspace.greet();
        pump();

        Resource file = Resource.of(CgPath.of(PROJECT, "Main.java"));
        assertEquals("the server refused a local run, and said so on the capability",
                ScriptingMode.AUTHORIZED, workspace.capabilities().scriptingMode(file));
        assertFalse("...so the Run command must not compile and execute here",
                workspace.capabilities().scriptingMode(file).allowsLocalRun());
        assertTrue("...while reading is untouched: this is about what is IN a file, not the file",
                workspace.capabilities().mayRead(file));
    }

    /** ...and the default is what every host meant before there was a question to ask. */
    @Test
    public void aWorkspaceNobodyHasSpokenForRunsLocally() throws IOException {
        serve(oneProject());
        WorkspaceClient workspace = WorkspaceClient.over(clientEnd::call, clientEnd::onNotify, CgPlainOps.INSTANCE);
        workspace.greet();
        pump();

        assertTrue("an unspoken-for workspace runs locally",
                workspace.capabilities().scriptingMode(
                        Resource.of(CgPath.of(PROJECT, "Main.java"))).allowsLocalRun());
    }
}
