package com.crystalgui.workbench;

import static org.junit.Assert.assertNull;
import com.crystalgraphics.job.reply.CgPendingReply;
import com.crystalgui.fs.CgPath;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.function.BooleanSupplier;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import com.crystalgraphics.net.CgInMemoryTransport;
import com.crystalgraphics.net.protocol.CgProtocolConnection;
import com.crystalgraphics.net.protocol.CgProtocols;
import com.crystalgraphics.serialization.CgPlainOps;
import com.crystalgraphics.storage.config.CgInMemoryConfigStorage;
import com.crystalgui.core.notify.NotificationService;
import com.crystalgui.document.Document;
import com.crystalgui.ui.event.DragEvent;
import com.crystalgui.ui.service.TransferFiles;
import org.joml.Vector2f;
import com.crystalgui.core.data.ReadOnlyVec2f;
import com.crystalgui.document.DocumentState;
import com.crystalgui.document.TextDocumentModel;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.fs.project.ProjectRegistry;
import com.crystalgui.fs.project.WorkspaceProject;
import com.crystalgui.fs.provider.InMemoryFileSystem;
import com.crystalgui.fs.server.FileLane;
import com.crystalgui.fs.server.ProjectManager;
import com.crystalgui.fs.server.WorkspaceActor;
import com.crystalgui.fs.server.WorkspaceBinding;
import com.crystalgui.fs.server.WorkspacePermission;
import com.crystalgui.fs.server.WorkspaceService;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.text.Change;
import com.crystalgui.text.ChangeSet;
import com.crystalgui.ui.dom.NodeQueries;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;
import com.crystalgui.widget.texteditor.TextEditor;
import com.crystalgui.document.EditorInput;
import com.crystalgui.workbench.editor.TextEditorView;
import com.crystalgui.workbench.diff.ConflictDialog;

/** A file outside the project: saved where it is, and never written over when something else changed it. */
public class OutsideFileTest extends UiDocumentTestBase {

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    private Workbench workbench;
    private WorkspaceService service;
    private UIElement root;
    private final CgInMemoryConfigStorage storage = new CgInMemoryConfigStorage();
    private CgInMemoryTransport<Object>[] link;
    private CgProtocolConnection<Object> serverEnd;
    private CgProtocolConnection<Object> clientEnd;
    private Path file;
    private Resource resource;

    @Before
    public void openTheFile() throws IOException {
        CgProtocols.resetForTesting();
        service = new WorkspaceService(
                new ProjectRegistry().register(() -> List.of(
                        new WorkspaceProject("scratch", "Scratch", Paths.get("/srv/scratch")))),
                new InMemoryFileSystem(), WorkspacePermission.ALLOW_ALL);
        openWorkbench();

        file = folder.newFile("notes.txt").toPath();
        write("first");
        resource = LocalFiles.resource(file);
        workbench.open(resource);
        try {
            waitFor("the file to open", () -> open() != null && workbench.activeResource() != null);
        } catch (AssertionError e) {
            throw new AssertionError("open=" + open() + " active=" + workbench.activeResource() + " panels="
                    + workbench.dock().allPanels() + " tabs=" + workbench.editors().tabs().stream()
                    .map(t -> t.resource() + " " + t.state()).toList());
        }
    }

    private void openWorkbench() {
        link = CgInMemoryTransport.pair();
        serverEnd = CgProtocols.open(link[0], CgPlainOps.INSTANCE, () -> { }, "host");
        clientEnd = CgProtocols.open(link[1], CgPlainOps.INSTANCE, () -> { }, null);
        new WorkspaceBinding<>(service, new ProjectManager(service, FileLane.inline()), WorkspaceActor.LOCAL, "host",
                CgPlainOps.INSTANCE).installOn(serverEnd);
        WorkspaceClient client = WorkspaceClient.of(clientEnd).setStorage(storage);
        workbench = new Workbench(client.project("scratch"));
        root = new UIElement().layout(l -> l.width(1200).height(800));
        root.append(workbench);
        document.append(root);
        document.styleEngine().addStylesheet(StyleSheet.DEFAULT);
    }

    /** The editor closed and opened again: a new client and workbench over the same files and records. */
    private void restart() {
        reopen(new WorkbenchSession(workbench).toJson(1200, 800));
    }

    private void reopen(String session) {
        closeWorkbench();
        root.removeSelf();
        CgProtocols.resetForTesting();
        openWorkbench();
        WorkbenchSession restored = new WorkbenchSession(workbench);
        assertTrue(restored.fromJson(session));
        for (int i = 0; i < 40; i++) {
            restored.tick();
            frames(1);
        }
    }

    @After
    public void closeWorkbench() {
        if (workbench != null) workbench.dispose();
        if (clientEnd != null) clientEnd.close("test over");
        if (serverEnd != null) serverEnd.close("test over");
        CgProtocols.resetForTesting();
    }

    @Test
    public void ctrlSWritesTheFile() {
        type("mine ");
        assertTrue(workbench.saveActiveFile());
        waitFor("the save", () -> read().equals("mine first"));
        waitFor("the tab to be clean", () -> !open().isDirty());
    }

    @Test
    public void anotherProgramsChangeReloadsAnUntouchedTab() {
        write("theirs");
        waitFor("the reload", () -> text().equals("theirs"));
        assertEquals(DocumentState.CLEAN, open().state());
    }

    @Test
    public void unsavedWorkOverAChangedFileAsksInsteadOfWriting() {
        type("mine ");
        write("theirs");
        waitFor("the conflict", () -> open().state() == DocumentState.CONFLICTING);
        workbench.saveActiveFile();
        frames(20);
        assertEquals("theirs", read());
        assertNotNull(NodeQueries.querySelector(document, "." + ConflictDialog.CLASS, false));
    }

    @Test
    public void aSaveThatBeatsTheWatcherIsStillRefused() {
        type("mine ");
        write("theirs");
        workbench.saveActiveFile();
        waitFor("the refusal", () -> open().state() == DocumentState.CONFLICTING);
        assertEquals("theirs", read());
    }

    @Test
    public void aDeletedFileTakesItsTab() throws IOException {
        Files.delete(file);
        waitFor("the tab to close", () -> open() == null);
    }

    @Test
    public void unsavedWorkOverADeletedFileIsKeptAndSavedBack() throws IOException {
        type("mine ");
        Files.delete(file);
        waitFor("the deletion", () -> open().state() == DocumentState.ORPHANED);
        workbench.saveActiveFile();
        waitFor("the file to be written back", () -> Files.exists(file) && read().equals("mine first"));
    }

    /** Another editor saving: the file is missing for a moment and then there again. */
    @Test
    public void aReplacedFileKeepsItsTab() throws IOException {
        Path beside = file.resolveSibling("notes.tmp");
        Files.write(beside, "theirs".getBytes(StandardCharsets.UTF_8));
        Files.delete(file);
        frames(20);
        Files.move(beside, file);
        waitFor("the reload", () -> open() != null && text().equals("theirs"));
    }

    @Test
    public void openInKnowsWhereBothKindsOfFileAre() {
        // The language mod registers one for project files, to say what a Java file declares
        workbench.workspace().registerScheme(Resource.SCHEME_PROJECT, asked -> new CgPendingReply<>(null));
        assertEquals(file, workbench.workspace().diskPath(LocalFiles.resource(file)));
        waitFor("the project's folder", () -> workbench.workspace().diskPath(Resource.of(CgPath.of("scratch", "Main.java"))) != null);
    }

    @Test
    public void aRestartBringsBackTheTab() {
        restart();
        waitFor("the restored tab", () -> open() != null && resource.equals(workbench.activeResource()));
        waitFor("its text", () -> open().state() == DocumentState.CLEAN && text().equals("first"));
    }

    @Test
    public void aRestartBringsBackUnsavedText() {
        type("mine ");
        frames(400);
        restart();
        workbench.editors().restoreUnsavedWork();
        waitFor("the unsaved text", () -> open() != null && open().isDirty() && text().equals("mine first"));
    }

    @Test
    public void aDroppedFolderSaysWhyNothingOpened() throws IOException {
        NotificationService notices = new NotificationService();
        NotificationService.install(notices, () -> null, () -> null);
        UIElement target = workbench.dock().activeGroup();
        ReadOnlyVec2f at = new ReadOnlyVec2f(new Vector2f());
        TransferFiles files = new TransferFiles(List.of(folder.newFolder("assets").toPath()), false);

        DragEvent.Over over = new DragEvent.Over(target, at, target, files);
        document.input().send(target, over);
        assertTrue("the drop was refused before it could say anything", over.isDefaultPrevented());
        document.input().send(target, new DragEvent.Drop(target, at, target, files));

        assertEquals("Only files can be opened", notices.history().get(0).getMessage());
    }

    @Test
    public void aDroppedProjectFileIsTheProjectsFile() {
        Resource main = Resource.of(CgPath.of("scratch", "src/Main.java"));
        waitFor("the project's folder", () -> workbench.workspace().diskPath(main) != null);
        assertEquals(main, workbench.inProject(LocalFiles.resource(Paths.get("/srv/scratch/src/Main.java"))));
        assertEquals(resource, workbench.inProject(resource));
    }

    @Test
    public void aRecentOutsideFileIsListed() {
        assertTrue(workbench.recentFiles().paths().contains(resource));
    }

    @Test
    public void aRestartPutsTheCaretBack() {
        caret().setCaret(3);
        frames(5);
        restart();
        waitFor("the restored caret", () -> open() != null && open().state() == DocumentState.CLEAN && caret().getCaret() == 3);
    }

    @Test
    public void aFileDeletedWhileClosedKeepsItsTabAndSaysSo() throws IOException {
        String session = new WorkbenchSession(workbench).toJson(1200, 800);
        Files.delete(file);
        reopen(session);
        waitFor("the failure", () -> NodeQueries.querySelectorAll(document, "*", false).stream()
                .anyMatch(e -> e instanceof UIText text && text.getText().contains("could not be opened")));
        assertEquals(1, workbench.dock().allPanels().size());
    }

    private TextEditor caret() {
        return ((TextEditorView) workbench.editors().tabFor(EditorInput.of(resource)).editor()).editor();
    }

    @Test
    public void theSameFileSpelledTwoWaysIsOne() {
        Path spelled = file.getParent().resolve(".").resolve(file.getFileName().toString());
        assertEquals(resource, LocalFiles.resource(spelled));
    }

    @Test
    public void aPreviewReachesTheFilesBesideAnOutsideDocumentOnly() throws IOException {
        Path picture = folder.newFile("a picture.png").toPath();
        assertEquals(LocalFiles.real(picture), LocalFiles.real(LocalFiles.beside(resource, "a%20picture.png")));
        assertNull(LocalFiles.beside(resource, "missing.png"));
        assertNull(LocalFiles.beside(resource, picture.toString()));
        assertNull(LocalFiles.beside(Resource.of(CgPath.of("scratch", "README.md")), "a%20picture.png"));
    }

    @Test
    public void closingAnUnsavedTabAsksFirst() {
        type("mine ");
        frames(4);
        workbench.dock().closePanel(workbench.dock().activePanel());
        frames(4);
        assertNotNull("closed with unsaved work and no question", open());
    }

    // ── Helpers ─────────────────────────────────────────────────────────────────────────────────

    private Document open() {
        return workbench.documents.get(resource);
    }

    private String text() {
        return ((TextDocumentModel) open().model()).buffer().toString();
    }

    private void type(String added) {
        TextDocumentModel model = (TextDocumentModel) open().model();
        model.buffer().edit(ChangeSet.of(model.buffer().length(), new Change(0, 0, added)));
        frames(2);
    }

    private void write(String text) {
        try {
            Files.write(file, text.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private String read() {
        try {
            return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** A frame, and one tick of the wire. */
    private void frames(int count) {
        for (int i = 0; i < count; i++) {
            frame();
            link[0].deliver();
            link[1].deliver();
            serverEnd.tick();
            clientEnd.tick();
            try {
                Thread.sleep(5);
            } catch (InterruptedException e) {
                throw new AssertionError(e);
            }
        }
    }

    private void waitFor(String what, BooleanSupplier done) {
        // A watcher polls on some platforms, so this is generous
        long until = System.currentTimeMillis() + 20_000;
        while (!done.getAsBoolean()) {
            if (System.currentTimeMillis() > until) throw new AssertionError("gave up waiting for " + what);
            frames(1);
        }
    }
}
