package com.crystalgui.headless;
import com.crystalgui.text.PeerSelection;
import com.crystalgui.text.Selection;
import com.crystalgui.text.TextBuffer;
import java.util.ArrayList;
import java.util.Random;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import com.crystalgraphics.job.reply.CgReply;
import com.crystalgraphics.net.CgInMemoryTransport;
import com.crystalgraphics.net.protocol.CgProtocolConnection;
import com.crystalgraphics.net.protocol.CgProtocols;
import com.crystalgraphics.serialization.CgPlainOps;
import com.crystalgraphics.storage.config.CgInMemoryConfigStorage;
import com.crystalgui.core.async.Owner;
import com.crystalgui.document.Document;
import com.crystalgui.document.DocumentKind;
import com.crystalgui.document.DocumentKinds;
import com.crystalgui.document.DocumentReference;
import com.crystalgui.document.DocumentState;
import com.crystalgui.document.TextDocumentModel;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.client.Workspace;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.fs.client.WorkspaceDocuments;
import com.crystalgui.fs.project.ProjectRegistry;
import com.crystalgui.fs.project.WorkspaceProject;
import com.crystalgui.fs.provider.InMemoryFileSystem;
import com.crystalgui.fs.server.FileLane;
import com.crystalgui.fs.server.ProjectManager;
import com.crystalgui.fs.server.WorkspaceActor;
import com.crystalgui.fs.server.WorkspaceBinding;
import com.crystalgui.fs.server.WorkspacePermission;
import com.crystalgui.fs.server.WorkspaceService;
import java.nio.file.Paths;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.rules.TemporaryFolder;

/** Two and three players typing in one file, each on a connection of their own with messages arriving late. */
public class SharedEditingTest {

    private static final CgPath PATH = CgPath.parse("proj:src/Main.java");
    private static final Resource MAIN = Resource.of(PATH);
    private static final String START = "class Main {}\n";

    @Rule
    public final TemporaryFolder unsaved = new TemporaryFolder();

    private final class Player {
        final String name;
        CgInMemoryTransport<Object>[] link;
        CgProtocolConnection<Object> server;
        CgProtocolConnection<Object> client;
        Workspace workspace;
        WorkspaceBinding<Object> binding;
        WorkspaceDocuments documents;
        Document document;
        DocumentReference reference;

        Player(String name) {
            this.name = name;
            connect();
            workspace = Workspace.of(client);
            workspace.setStorage(new CgInMemoryConfigStorage());
            documents = new WorkspaceDocuments(workspace.client(name), kinds);
        }

        void connect() {
            link = CgInMemoryTransport.pair();
            server = CgProtocols.open(link[0], CgPlainOps.INSTANCE, () -> { }, name);
            client = CgProtocols.open(link[1], CgPlainOps.INSTANCE, () -> { }, null);
            binding = new WorkspaceBinding<>(service, hub, () -> name, name, CgPlainOps.INSTANCE);
            binding.installOn(server);
        }

        void reconnect() {
            hub.forget(name);
            connect();
            workspace.rebind(client);
        }

        void step() {
            link[0].deliver();
            link[1].deliver();
            server.tick();
            client.tick();
        }

        void open() {
            CgReply<DocumentReference> reply = documents.open(MAIN);
            settle();
            assertNotNull(name + " could not open: " + reply.error(), reply.result());
            reference = reply.result();
            document = reference.document();
        }

        TextBuffer buffer() {
            return document.as(TextDocumentModel.class).buffer();
        }

        String text() {
            return buffer().toString();
        }
    }

    private InMemoryFileSystem files;
    private WorkspaceService service;
    private ProjectManager hub;
    private DocumentKinds kinds;
    private final List<Player> players = new ArrayList<>();

    @Before
    public void setUp() {
        CgProtocols.resetForTesting();
        files = new InMemoryFileSystem().seed("proj:src/Main.java", START);
        ProjectRegistry projects = new ProjectRegistry().register(() -> List.of(
                new WorkspaceProject("proj", "Proj", Paths.get("/srv/proj"))));
        service = new WorkspaceService(projects, files, WorkspacePermission.ALLOW_ALL);
        hub = new ProjectManager(service, FileLane.inline()).keepUnsavedIn(unsaved.getRoot().toPath());
        kinds = new DocumentKinds();
        kinds.contribute(Owner.PROCESS, DocumentKind.of("test:java", "Java")
                .files(DocumentKind.FilePatterns.extension("java"))
                .model(TextDocumentModel::of));
    }

    @After
    public void tearDown() {
        CgProtocols.resetForTesting();
    }

    private Player join(String name) {
        Player player = new Player(name);
        players.add(player);
        for (int i = 0; i < 12; i++) player.step();
        player.open();
        return player;
    }

    private void settle() {
        for (int i = 0; i < 30; i++) players.forEach(Player::step);
    }

    private String onDisk() throws IOException {
        return new String(files.read(PATH), StandardCharsets.UTF_8);
    }

    private void agree(String expected) {
        for (Player player : players) assertEquals(player.name, expected, player.text());
    }

    @Test
    public void whatOnePlayerTypesTheOtherSeesAndBothAreUnsavedUntilAnybodySaves() throws IOException {
        Player alice = join("alice");
        Player bob = join("bob");

        alice.buffer().insert(0, "// hi\n");
        settle();

        agree("// hi\n" + START);
        assertTrue(alice.document.isDirty());
        assertEquals(DocumentState.DIRTY, bob.document.state());

        CgReply<Void> saved = bob.documents.save(bob.document);
        settle();

        assertNull(String.valueOf(saved.error()), saved.error());
        assertEquals("// hi\n" + START, onDisk());
        assertEquals(DocumentState.CLEAN, alice.document.state());
        assertEquals(DocumentState.CLEAN, bob.document.state());
    }

    @Test
    public void threePlayersTypingAtOnceEndOnOneText() {
        List<Player> all = List.of(join("alice"), join("bob"), join("carol"));
        for (int seed = 0; seed < 20; seed++) {
            Random random = new Random(seed);
            for (int step = 0; step < 150; step++) {
                Player player = all.get(random.nextInt(all.size()));
                int what = random.nextInt(6);
                if (what == 0) {
                    int at = random.nextInt(player.buffer().length() + 1);
                    player.buffer().insert(at, player.name.substring(0, 1) + step + " ");
                } else if (what == 1) {
                    int at = random.nextInt(player.buffer().length() + 1);
                    player.buffer().replace(at, Math.min(player.buffer().length(), at + 4), "");
                } else if (what == 2) {
                    player.buffer().undo();
                } else {
                    player.step();
                }
            }
            settle();
            agree(all.get(0).text());
        }
    }

    @Test
    public void undoLeavesWhatTheOtherTyped() {
        Player alice = join("alice");
        Player bob = join("bob");
        alice.buffer().setCoalesceWindowMillis(0);

        alice.buffer().insert(0, "alice\n");
        settle();
        bob.buffer().insert(bob.buffer().length(), "bob\n");
        settle();
        alice.buffer().undo();
        settle();

        agree(START + "bob\n");
    }

    @Test
    public void someoneArrivingLaterSeesWhatIsUnsaved() {
        Player alice = join("alice");
        alice.buffer().insert(0, "draft\n");
        settle();

        Player bob = join("bob");

        assertEquals("draft\n" + START, bob.text());
        assertTrue(bob.document.isDirty());
    }

    @Test
    public void typingWhileDisconnectedArrivesOnReconnect() {
        Player alice = join("alice");
        Player bob = join("bob");

        // Sent, and the connection dies before anything comes back
        alice.buffer().insert(0, "a");
        alice.link[0].deliver();
        alice.server.tick();
        alice.buffer().insert(1, "b");
        bob.buffer().insert(bob.buffer().length(), "z");
        bob.step();
        alice.reconnect();
        alice.buffer().insert(2, "c");
        settle();

        agree("abc" + START + "z");
    }

    @Test
    public void closingWithoutSavingKeepsTheTextForWhoeverStillHasIt() {
        Player alice = join("alice");
        Player bob = join("bob");
        alice.buffer().insert(0, "kept\n");
        settle();

        alice.documents.discardOnClose(MAIN);
        alice.reference.dispose();
        players.remove(alice);
        for (int i = 0; i < 12; i++) alice.step();
        settle();
        assertEquals("kept\n" + START, bob.text());

        bob.documents.discardOnClose(MAIN);
        bob.reference.dispose();
        settle();

        assertEquals(START, join("carol").text());
    }

    @Test
    public void anEditMadeOnDiskMergesInAroundWhatIsBeingTyped() throws IOException {
        Player alice = join("alice");
        alice.buffer().insert(0, "// mine\n");
        settle();

        files.seed("proj:src/Main.java", "class Main {}\n// outside\n");
        hub.touched(PATH, "editor outside");
        settle();

        agree("// mine\nclass Main {}\n// outside\n");
    }

    @Test
    public void savingOverAWriteNobodyReportedKeepsBoth() throws IOException {
        Player alice = join("alice");
        alice.buffer().insert(0, "// mine\n");
        settle();
        files.seed("proj:src/Main.java", "class Main {}\n// outside\n");

        CgReply<Void> saved = alice.documents.save(alice.document);
        settle();

        assertNull(String.valueOf(saved.error()), saved.error());
        assertEquals("// mine\nclass Main {}\n// outside\n", onDisk());
        agree(onDisk());
    }

    @Test
    public void eachSeesWhereTheOthersAre() {
        Player alice = join("alice");
        Player bob = join("bob");

        alice.buffer().publishSelections(List.of(new Selection(6, 10)));
        settle();
        PeerSelection seen = bob.buffer().peers().iterator().next();
        assertEquals("alice", seen.name());
        assertEquals(List.of(new Selection(6, 10)), seen.selections());
        assertTrue("nobody is shown their own", alice.buffer().peers().isEmpty());

        // Text typed before it pushes it along, and whoever joins later is told of it
        bob.buffer().insert(0, "// ");
        settle();
        assertEquals(List.of(new Selection(9, 13)), bob.buffer().peers().iterator().next().selections());
        assertEquals(List.of(new Selection(9, 13)), join("carol").buffer().peers().iterator().next().selections());

        alice.reference.dispose();
        players.remove(alice);
        for (int i = 0; i < 12; i++) alice.step();
        settle();
        assertTrue(bob.buffer().peers().isEmpty());
    }

    @Test
    public void unsavedEditsSurviveARestartOfTheServer() {
        Player alice = join("alice");
        alice.buffer().insert(0, "not yet saved\n");
        settle();
        hub.close();

        hub = new ProjectManager(service, FileLane.inline()).keepUnsavedIn(unsaved.getRoot().toPath());
        alice.reconnect();
        settle();

        Player bob = join("bob");
        assertEquals("not yet saved\n" + START, bob.text());
        assertEquals("not yet saved\n" + START, alice.text());
    }
}
