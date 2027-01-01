package com.crystalgui.workbench.explorer;

import com.crystalgraphics.net.CgInMemoryTransport;
import com.crystalgraphics.net.protocol.CgProtocolConnection;
import com.crystalgraphics.net.protocol.CgProtocols;
import com.crystalgraphics.serialization.CgPlainOps;
import com.crystalgui.fs.project.ProjectRegistry;
import com.crystalgraphics.platform.input.CgClipboard;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.fs.project.WorkspaceProject;
import com.crystalgui.fs.provider.InMemoryFileSystem;
import com.crystalgui.fs.server.FileLane;
import com.crystalgui.fs.server.ProjectManager;
import com.crystalgui.fs.server.WorkspaceActor;
import com.crystalgui.fs.server.WorkspaceBinding;
import com.crystalgui.fs.server.WorkspacePermission;
import com.crystalgui.fs.server.WorkspaceService;
import com.crystalgui.testsupport.TestPlatformService;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.service.TransferData;
import com.crystalgui.ui.service.TransferFiles;
import com.crystalgui.ui.service.TransferPicture;
import com.crystalgui.ui.service.UiClipboard;
import com.crystalgui.workbench.ProjectImport;
import com.crystalgui.workbench.Workbench;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;

import static org.junit.Assert.*;

/** Project files out to the computer's clipboard, and in from it. */
public class ExplorerFilesTest extends UiDocumentTestBase {

    private static final String PROJECT = "scratch";

    private final InMemoryFileSystem files = new InMemoryFileSystem()
            .seed("scratch:src/Main.java", "class Main { }")
            .seed("scratch:notes.md", "mine");
    private Workbench workbench;
    private ProjectFileTree tree;
    private CgInMemoryTransport<Object>[] link;
    private CgProtocolConnection<Object> serverEnd;
    private CgProtocolConnection<Object> clientEnd;

    @Before
    public void openWorkbench() {
        TestPlatformService.install();
        UiClipboard.process().clear();
        CgProtocols.resetForTesting();
        files.mkdir(CgPath.of(PROJECT, "in"));
        WorkspaceService service = new WorkspaceService(
                new ProjectRegistry().register(() -> List.of(
                        new WorkspaceProject(PROJECT, "Scratch", Paths.get("/srv/scratch")))),
                files, WorkspacePermission.ALLOW_ALL);
        link = CgInMemoryTransport.pair();
        serverEnd = CgProtocols.open(link[0], CgPlainOps.INSTANCE, () -> { }, "host");
        clientEnd = CgProtocols.open(link[1], CgPlainOps.INSTANCE, () -> { }, null);
        new WorkspaceBinding<>(service, new ProjectManager(service, FileLane.inline()), WorkspaceActor.LOCAL, "host",
                CgPlainOps.INSTANCE).installOn(serverEnd);
        WorkspaceClient workspace = WorkspaceClient.of(clientEnd);
        workbench = new Workbench(workspace.project(PROJECT));
        document.append(workbench);
        tree = new ProjectFileTree(workspace, workbench.projectListing(), workbench.decorations());
        pumpUntil(() -> !workbench.projects().roots().isEmpty());
    }

    @After
    public void closeWorkbench() {
        workbench.dispose();
        UiClipboard.process().clear();
        CgProtocols.resetForTesting();
    }

    private void pumpUntil(BooleanSupplier done) {
        long until = System.currentTimeMillis() + 5000;
        while (!done.getAsBoolean()) {
            assertTrue("never happened", System.currentTimeMillis() < until);
            frame();
            link[0].deliver();
            link[1].deliver();
            serverEnd.tick();
            clientEnd.tick();
            JobScheduler.shared().drain();
        }
    }

    private boolean exists(String path) {
        try {
            files.stat(CgPath.of(PROJECT, path));
            return true;
        } catch (RuntimeException absent) {
            return false;
        }
    }

    private String text(String path) {
        return new String(files.read(CgPath.of(PROJECT, path)), StandardCharsets.UTF_8);
    }

    @Test
    public void aCopyWritesTheFilesWhereOtherProgramsCanReadThem() throws IOException {
        List<Object> added = new ArrayList<>();
        // The folder's row is listed before it is copied, as a selected row is
        pumpUntil(() -> {
            workbench.projects().children(CgPath.of(PROJECT, ""));
            return tree.isDirectory(CgPath.of(PROJECT, "src"));
        });

        ExplorerFiles.export(workbench, tree,
                Arrays.asList(CgPath.of(PROJECT, "src"), CgPath.of(PROJECT, "notes.md")), added::add);
        pumpUntil(() -> !added.isEmpty());

        TransferFiles copied = (TransferFiles) added.get(0);
        assertFalse("a cut there must not take the project's files", copied.cut());
        assertEquals(2, copied.files().size());
        Path src = copied.files().get(0);
        assertEquals("src", src.getFileName().toString());
        assertEquals("class Main { }", new String(Files.readAllBytes(src.resolve("Main.java")), StandardCharsets.UTF_8));
    }

    @Test
    public void aCopiedPictureIsSavedAsAPng() {
        UiClipboard.process().put(TransferData.of(TransferPicture.ofPixels(new byte[]{1, 2, 3, -1}, 1, 1)));
        // Another process's copy is only its forms
        UiClipboard.process().clear();
        pumpUntil(() -> !workbench.projects().children(CgPath.of(PROJECT, "")).isEmpty());
        TransferPicture pasted = UiClipboard.process().read(TransferPicture.class).result();

        ProjectImport.picture(workbench, pasted, CgPath.of(PROJECT, "in"), path -> { });
        pumpUntil(() -> exists("in/image.png"));

        assertEquals('P', files.read(CgPath.of(PROJECT, "in/image.png"))[1]);
        assertEquals(1, TransferPicture.ofFile(files.read(CgPath.of(PROJECT, "in/image.png"))).bitmap()[0]);
    }

    @Test
    public void severalFilesAreAllAdded() throws IOException {
        Path outside = Files.createTempDirectory("cgui-explorer-test");
        List<Path> picked = List.of(outside.resolve("one.txt"), outside.resolve("two.txt"), outside.resolve("three.txt"));
        for (Path file : picked) Files.write(file, "text".getBytes(StandardCharsets.UTF_8));
        pumpUntil(() -> !workbench.projects().children(CgPath.of(PROJECT, "")).isEmpty());

        ProjectImport.files(workbench, picked, CgPath.of(PROJECT, "in"), added -> { });
        pumpUntil(() -> exists("in/one.txt") && exists("in/two.txt") && exists("in/three.txt"));
    }

    @Test
    public void aPasteCopiesFoldersInUnderFreeNames() throws IOException {
        Path outside = Files.createTempDirectory("cgui-explorer-test");
        Path folder = Files.createDirectories(outside.resolve("src"));
        Files.write(folder.resolve("Extra.java"), "class Extra { }".getBytes(StandardCharsets.UTF_8));
        pumpUntil(() -> !workbench.projects().children(CgPath.of(PROJECT, "")).isEmpty());

        ProjectImport.files(workbench, List.of(folder), CgPath.of(PROJECT, ""), added -> { });
        pumpUntil(() -> exists("src copy/Extra.java"));

        assertEquals("class Extra { }", text("src copy/Extra.java"));
        assertEquals("the folder that was there is untouched", "class Main { }", text("src/Main.java"));
        assertTrue("the player's own files stay", Files.exists(folder.resolve("Extra.java")));
    }
}
