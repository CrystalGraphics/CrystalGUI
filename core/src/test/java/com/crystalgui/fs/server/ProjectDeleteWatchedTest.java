package com.crystalgui.fs.server;

import com.crystalgraphics.job.CgJob;
import com.crystalgraphics.mc.CgHotReload;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;

public class ProjectDeleteWatchedTest {

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    /** As the game runs it: live reload watching the project's assets, the delete on another thread. */
    @Test
    public void aProjectBeingWatchedByLiveReloadIsDeleted() throws Exception {
        Path root = folder.getRoot().toPath();
        WorkspaceHost host = new WorkspaceHost(new WorkspaceHost.Host() {
            @Override public Path root() { return root; }
            @Override public WorkspacePermission permission() { return WorkspacePermission.ALLOW_ALL; }
            @Override public WorkspaceActor actorFor(Object peer) { return WorkspaceActor.LOCAL; }
            @Override public FileLane files() { return FileLane.inline(); }
        });
        try {
            WorkspaceService service = host.service();
            String id = service.createProject(WorkspaceActor.LOCAL, "Alpha", true, false).id();
            Files.createDirectories(root.resolve(id).resolve("src/main/resources/assets"));
            frames(host, 100);

            AtomicReference<Throwable> failed = new AtomicReference<>();
            Thread deleting = new Thread(() -> {
                try {
                    service.trusted().deleteProject(WorkspaceActor.LOCAL, id);   // as a client's request does
                } catch (Throwable thrown) {
                    failed.set(thrown);
                }
            });
            deleting.start();
            while (deleting.isAlive()) frames(host, 1);

            assertNull(failed.get() == null ? null : failed.get().toString(), failed.get());
            assertFalse(Files.exists(root.resolve(id)));
        } finally {
            host.reset();
        }
    }

    private static void frames(WorkspaceHost host, int count) throws InterruptedException {
        for (int i = 0; i < count; i++) {
            host.tick(1f);   // past the sweep's interval, so every frame looks for projects to mount
            CgJob.drain();
            CgHotReload.tick();
            Thread.sleep(16);
        }
    }
}
