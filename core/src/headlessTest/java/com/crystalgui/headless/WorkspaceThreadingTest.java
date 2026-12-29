package com.crystalgui.headless;

import com.crystalgraphics.job.reply.CgReply;
import com.crystalgraphics.net.CgInMemoryTransport;
import com.crystalgraphics.net.protocol.CgProtocolConnection;
import com.crystalgraphics.net.protocol.CgProtocols;
import com.crystalgraphics.serialization.CgPlainOps;
import com.crystalgraphics.serialization.CgStateMap;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.fs.project.ProjectRegistry;
import com.crystalgui.fs.project.WorkspaceProject;
import com.crystalgui.fs.protocol.FsError;
import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.fs.protocol.FsMethods;
import com.crystalgui.fs.provider.CgFileSystem;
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

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** File work runs off the server's thread, in order, and a client of another version is refused. */
public class WorkspaceThreadingTest {

    private static final Resource MAIN = Resource.of(CgPath.parse("proj:Main.java"));

    private final List<Thread> readers = new CopyOnWriteArrayList<>();
    private final FileLane files = FileLane.background();
    private CgInMemoryTransport<Object>[] link;
    private CgProtocolConnection<Object> serverSide;
    private CgProtocolConnection<Object> clientSide;

    @Before
    public void setUp() {
        CgProtocols.resetForTesting();
        InMemoryFileSystem memory = new InMemoryFileSystem().seed("proj:Main.java", "one");
        CgFileSystem disk = (CgFileSystem) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] {CgFileSystem.class}, (proxy, method, args) -> {
                    if (method.getName().equals("read")) readers.add(Thread.currentThread());
                    try {
                        return method.invoke(memory, args);
                    } catch (InvocationTargetException thrown) {
                        throw thrown.getCause();
                    }
                });
        ProjectRegistry projects = new ProjectRegistry().register(() -> List.of(
                new WorkspaceProject("proj", "Proj", Paths.get("/srv/proj"))));
        WorkspaceService service = new WorkspaceService(projects, disk, WorkspacePermission.ALLOW_ALL);

        link = CgInMemoryTransport.pair();
        serverSide = CgProtocols.open(link[0], CgPlainOps.INSTANCE, () -> { }, "alice");
        clientSide = CgProtocols.open(link[1], CgPlainOps.INSTANCE, () -> { }, null);
        new WorkspaceBinding<>(service, new ProjectManager(service, FileLane.inline()), WorkspaceActor.LOCAL, "alice", CgPlainOps.INSTANCE)
                .runFilesOn(files).installOn(serverSide);
    }

    @After
    public void tearDown() {
        CgProtocols.resetForTesting();
    }

    private void pumpUntil(BooleanSupplier done) throws InterruptedException {
        for (int i = 0; i < 500 && !done.getAsBoolean(); i++) {
            link[0].deliver();
            link[1].deliver();
            serverSide.tick();
            clientSide.tick();
            files.deliver();
            Thread.sleep(2);
        }
        assertTrue("never answered", done.getAsBoolean());
    }

    @Test
    public void filesAreReadOffTheServersThreadAndAnsweredInOrder() throws InterruptedException {
        WorkspaceClient client = WorkspaceClient.of(clientSide);
        List<String> answered = new ArrayList<>();
        client.files().readWhole(MAIN)
                .then(read -> answered.add("read " + new String(read.bytes(), StandardCharsets.UTF_8)));
        CgReply<?> written = client.files().write(MAIN, "two".getBytes(StandardCharsets.UTF_8), null)
                .then(etag -> answered.add("wrote"));

        pumpUntil(() -> written.isDone() && answered.size() == 2);

        assertEquals(List.of("read one", "wrote"), answered);
        assertFalse(readers.isEmpty());
        assertFalse("read on the server's thread", readers.contains(Thread.currentThread()));
    }

    @Test
    public void aClientOfAnotherVersionIsRefused() throws InterruptedException {
        List<String> errors = new ArrayList<>();
        clientSide.call(FsMethods.HELLO.name(), new CgStateMap<>(CgPlainOps.INSTANCE,
                        FsMessages.HELLO_REQUEST.encode(CgPlainOps.INSTANCE, new FsMessages.HelloRequest(1))),
                ok -> errors.add("answered"), errors::add);
        clientSide.call(FsMethods.PROJECTS.name(), null, ok -> errors.add("answered"), errors::add);

        pumpUntil(() -> errors.size() == 2);

        assertTrue(errors.toString(), errors.stream().allMatch(e -> e.startsWith(FsError.VERSION_MISMATCH)));
    }
}
