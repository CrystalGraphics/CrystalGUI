package com.crystalgui.desktop.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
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
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgModifiers;
import com.crystalgraphics.serialization.CgPlainOps;
import com.crystalgraphics.storage.config.CgInMemoryConfigStorage;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.core.dispose.Disposer;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.document.Document;
import com.crystalgui.document.TextDocumentModel;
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
import com.crystalgui.style.theme.UiThemeManager;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.text.Change;
import com.crystalgui.text.ChangeSet;
import com.crystalgui.testsupport.TestPlatformService;
import com.crystalgui.text.lang.ProjectSourcesRegistry;
import com.crystalgui.ui.input.keymap.KeyBinding;
import com.crystalgui.ui.service.TransferData;
import com.crystalgui.ui.service.TransferFiles;
import com.crystalgui.ui.service.UiClipboard;
import com.crystalgui.widget.config.inspector.InspectorRegistry;
import com.crystalgui.workbench.LocalFiles;
import com.crystalgui.workbench.OpenInCommands;
import com.crystalgui.workbench.app.WorkbenchApplication;

/** Keys on files outside the project, pressed in the running editor application. */
public class OutsideFileKeyTest extends UiDocumentTestBase {

    private static final ApplicationKind KIND = ApplicationKind.define("test:outside").title("Outside").multiInstance()
            .needs(WorkspaceClient.class)
            .launch(context -> WorkbenchApplication.of(context).project("scratch").start()).build();

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    private CgInMemoryTransport<Object>[] link;
    private CgProtocolConnection<Object> serverEnd, clientEnd;
    private Desktop desktop;
    private WorkbenchApplication app;

    @Before
    public void launch() throws IOException {
        CgProtocols.resetForTesting();
        WorkspaceService service = new WorkspaceService(
                new ProjectRegistry().register(() -> List.of(
                        new WorkspaceProject("scratch", "Scratch", Paths.get("/srv/scratch")))),
                new InMemoryFileSystem(), WorkspacePermission.ALLOW_ALL);
        link = CgInMemoryTransport.pair();
        serverEnd = CgProtocols.open(link[0], CgPlainOps.INSTANCE, () -> { }, "host");
        clientEnd = CgProtocols.open(link[1], CgPlainOps.INSTANCE, () -> { }, null);
        new WorkspaceBinding<>(service, new ProjectManager(service, FileLane.inline()), WorkspaceActor.LOCAL, "host",
                CgPlainOps.INSTANCE).installOn(serverEnd);
        WorkspaceClient workspace = WorkspaceClient.of(clientEnd);
        desktop = Desktop.of(document);
        desktop.runtime().useStorage(folder.newFolder("home").toPath());
        desktop.applications().install(KIND);
        app = (WorkbenchApplication) desktop.applications().launch(KIND, workspace, new CgInMemoryConfigStorage());
        assertNotNull(app);
        pump(10);
    }

    @After
    public void close() {
        releaseModifiers();
        for (Application running : desktop.applications().running()) running.dispose();
        UiThemeManager.getInstance().resetForTesting();
        InspectorRegistry.resetForTesting();
        ProjectSourcesRegistry.resetForTesting();
        Disposer.resetForTesting();
        CgProtocols.resetForTesting();
    }

    @Test
    public void ctrlSWritesAFileOutsideTheProject() throws IOException {
        Path file = folder.newFile("to do.txt").toPath();
        Files.write(file, "first".getBytes(StandardCharsets.UTF_8));
        app.workbench().open(LocalFiles.resource(file));
        waitFor(() -> app.workbench().activeDocument() != null);
        Document open = app.workbench().activeDocument();
        ((TextDocumentModel) open.model()).buffer()
                .edit(ChangeSet.of(5, new Change(0, 0, "mine ")));
        pump(5);

        assertTrue("Ctrl+S was not handled", chord(CgKeyCodes.KEY_S, CgModifiers.CTRL));

        waitFor(() -> "mine first".equals(read(file)));
        assertEquals("mine first", read(file));
    }

    @Test
    public void ctrlVOpensACopiedFileWithNothingOpen() throws IOException {
        Path file = folder.newFile("copied.txt").toPath();
        // The in-memory clipboard, never the machine's
        TestPlatformService.install();
        int[] empty = centreOf(app.workbench().dock());
        click(empty[0], empty[1]);
        UiClipboard.process().put(TransferData.of(new TransferFiles(List.of(file), false)));
        pump(2);

        // Not chord(): it reinstalls the platform, which empties the clipboard
        TestPlatformService.holdModifiers(CgModifiers.CTRL);
        keyPress(CgKeyCodes.KEY_V);

        waitFor(() -> app.workbench().activeDocument() != null);
        assertNotNull("nothing opened", app.workbench().activeDocument());
    }

    @Test
    public void ctrlVWorksStraightAfterTheLastTabCloses() throws IOException {
        closeTheOnlyFile();
        assertEquals(app.workbench().dock().activeGroup(), document.focus().focused());
        pasteCopiedFile();
    }

    @Test
    public void ctrlVWorksAfterClickingWhereTheLastTabWas() throws IOException {
        closeTheOnlyFile();
        int[] empty = centreOf(app.workbench().dock().activeGroup());
        click(empty[0], empty[1]);
        pasteCopiedFile();
    }

    /** A second command on F5 wins over Open In wherever both are enabled. Not pressed: it starts a program. */
    @Test
    public void onlyOpenInClaimsF5() {
        List<String> claiming = document.getCommands().declaredBindings().bindings().stream()
                .filter(binding -> binding.getChord().toString().equals("F5"))
                .map(KeyBinding::getCommandId).toList();
        assertEquals(List.of(OpenInCommands.EXPLORER), claiming);
    }

    private void closeTheOnlyFile() throws IOException {
        Path file = folder.newFile("closed.txt").toPath();
        app.workbench().open(LocalFiles.resource(file));
        waitFor(() -> app.workbench().activeDocument() != null);
        pump(5);
        app.workbench().dock().closePanel(app.workbench().dock().activePanel());
        pump(10);
    }

    private void pasteCopiedFile() throws IOException {
        Path file = folder.newFile("pasted.txt").toPath();
        TestPlatformService.install();
        UiClipboard.process().put(TransferData.of(new TransferFiles(List.of(file), false)));
        pump(2);
        TestPlatformService.holdModifiers(CgModifiers.CTRL);
        keyPress(CgKeyCodes.KEY_V);
        BooleanSupplier opened = () -> app.workbench().activeDocument() != null
                && app.workbench().activeDocument().resource().name().equals("pasted.txt");
        waitFor(opened);
        assertTrue("nothing opened; active=" + app.workbench().activeDocument() + " focus=" + document.focus().focused(),
                opened.getAsBoolean());
    }

    private static String read(Path file) {
        try {
            return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        } catch (IOException gone) {
            return null;
        }
    }

    private void waitFor(BooleanSupplier done) {
        for (int i = 0; i < 400 && !done.getAsBoolean(); i++) {
            pump(1);
            try {
                Thread.sleep(5);
            } catch (InterruptedException e) {
                throw new AssertionError(e);
            }
        }
    }

    private void pump(int count) {
        for (int i = 0; i < count; i++) {
            frame();
            link[0].deliver();
            link[1].deliver();
            serverEnd.tick();
            clientEnd.tick();
        }
    }
}
