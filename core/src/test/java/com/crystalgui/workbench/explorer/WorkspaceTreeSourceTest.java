package com.crystalgui.workbench.explorer;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import java.nio.file.Paths;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import com.crystalgraphics.net.CgInMemoryTransport;
import com.crystalgraphics.net.protocol.CgProtocolConnection;
import com.crystalgraphics.net.protocol.CgProtocols;
import com.crystalgraphics.serialization.CgPlainOps;
import com.crystalgui.fs.CgPath;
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

public class WorkspaceTreeSourceTest {

    private static final String PROJECT = "scratch";

    private CgInMemoryTransport<Object>[] link;
    private CgProtocolConnection<Object> serverEnd;
    private CgProtocolConnection<Object> clientEnd;
    private WorkspaceClient workspace;
    private WorkspaceTreeSource source;

    @Before
    public void openWorkspace() {
        CgProtocols.resetForTesting();

        InMemoryFileSystem files = new InMemoryFileSystem().seed(PROJECT + ":Main.java", "class Main { }");
        WorkspaceService service = new WorkspaceService(
                new ProjectRegistry().register(() -> List.of(
                        new WorkspaceProject(PROJECT, "Scratch", Paths.get("/srv/scratch")))),
                files, WorkspacePermission.ALLOW_ALL);

        link = CgInMemoryTransport.pair();
        serverEnd = CgProtocols.open(link[0], CgPlainOps.INSTANCE, () -> { }, "host");
        clientEnd = CgProtocols.open(link[1], CgPlainOps.INSTANCE, () -> { }, null);
        new WorkspaceBinding<>(service, new ProjectManager(service, FileLane.inline()), WorkspaceActor.LOCAL, "host",
                CgPlainOps.INSTANCE).installOn(serverEnd);

        workspace = WorkspaceClient.of(clientEnd);
        source = new WorkspaceTreeSource(workspace);
    }

    @After
    public void close() {
        if (clientEnd != null) clientEnd.close("test over");
        if (serverEnd != null) serverEnd.close("test over");
        CgProtocols.resetForTesting();
    }

    private void settle() {
        for (int i = 0; i < 12; i++) {
            link[0].deliver();
            link[1].deliver();
            serverEnd.tick();
            clientEnd.tick();
        }
    }

    /** Its arrow opens nothing. One not read yet has it, as nobody knows, and so has one a new file is being named in. */
    @Test
    public void onlyAFolderWithSomethingInItOpens() {
        CgPath folder = CgPath.of(PROJECT, "empty");
        source.loadProjects(() -> { }, () -> { });
        workspace.files().mkdir(Resource.of(folder));
        settle();
        source.children(CgPath.of(PROJECT, ""));
        settle();
        assertTrue(source.isDirectory(folder));
        assertTrue("not read yet", source.hasChildren(folder));

        source.children(folder);
        settle();
        assertFalse("read, and empty", source.hasChildren(folder));
        assertTrue("still a folder", source.isDirectory(folder));

        source.beginPendingNew(folder, false);
        assertTrue(source.hasChildren(folder));
        source.endPendingNew();

        workspace.files().create(Resource.of(folder.resolve("a.txt")), new byte[0]);
        settle();
        source.invalidate(folder);
        settle();
        assertTrue(source.hasChildren(folder));
        assertFalse(source.hasChildren(folder.resolve("a.txt")));
    }
}
