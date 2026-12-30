package com.crystalgui.headless;

import static org.junit.Assert.assertTrue;
import java.util.List;
import java.nio.file.Files;
import com.crystalgui.fs.project.WorkspaceProject;
import com.crystalgui.fs.project.ProjectRegistry;
import com.crystalgui.fs.provider.LocalFileSystem;
import com.crystalgui.fs.CgFileSystemException;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.provider.InMemoryFileSystem;
import com.crystalgui.fs.server.DiskTrash;
import com.crystalgui.fs.server.WorkspaceTrash;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;

public class DiskTrashTest {

    @Rule
    public final TemporaryFolder temp = new TemporaryFolder();

    @Test
    public void aDeletedFolderComesBackAfterARestart() throws IOException {
        Path root = temp.newFolder("trash").toPath();
        InMemoryFileSystem files = new InMemoryFileSystem().seed("p:dir/a.txt", "one").seed("p:dir/b.txt", "two");
        CgPath dir = CgPath.parse("p:dir");
        String id = new DiskTrash(root).take(files, dir, "someone");
        assertFalse(files.exists(dir));

        DiskTrash restarted = new DiskTrash(root);
        WorkspaceTrash.Entry entry = restarted.list("p").get(0);
        assertEquals(id, entry.id());
        assertEquals("someone", entry.actor());
        assertEquals(6, entry.size());
        restarted.restore(files, id);

        assertArrayEquals("two".getBytes(StandardCharsets.UTF_8), files.read(CgPath.parse("p:dir/b.txt")));
        assertEquals(0, restarted.list("p").size());
    }

    @Test
    public void aFolderOnDiskIsMovedOutAndBack() throws IOException {
        Path project = temp.newFolder("project").toPath();
        Files.createDirectories(project.resolve("dir/empty"));
        Files.write(project.resolve("dir/a.txt"), "one".getBytes(StandardCharsets.UTF_8));
        WorkspaceProject served = new WorkspaceProject("p", "p", project);
        LocalFileSystem files = new LocalFileSystem(new ProjectRegistry().register(() -> List.of(served)));
        Path root = temp.newFolder("moved").toPath();
        DiskTrash trash = new DiskTrash(root);

        String id = trash.take(files, CgPath.parse("p:dir"), "someone");
        assertFalse(Files.exists(project.resolve("dir")));
        assertTrue(Files.isRegularFile(root.resolve("p").resolve(id).resolve("content/a.txt")));
        assertEquals(3, trash.list("p").get(0).size());

        trash.restore(files, id);
        assertTrue(Files.isDirectory(project.resolve("dir/empty")));
        assertArrayEquals("one".getBytes(StandardCharsets.UTF_8), Files.readAllBytes(project.resolve("dir/a.txt")));
        assertEquals(0, trash.list("p").size());
    }

    @Test
    public void anIdThatIsAPathReachesNothing() throws IOException {
        DiskTrash trash = new DiskTrash(temp.newFolder("trash").toPath());
        assertFalse(trash.purge(".."));
        assertThrows(CgFileSystemException.class, () -> trash.restore(new InMemoryFileSystem(), "../x"));
    }
}
