package com.crystalgui.headless;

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
        String id = new DiskTrash(root).capture(files, dir, "someone");
        files.delete(dir, true);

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
    public void anIdThatIsAPathReachesNothing() throws IOException {
        DiskTrash trash = new DiskTrash(temp.newFolder("trash").toPath());
        assertFalse(trash.purge(".."));
        assertThrows(CgFileSystemException.class, () -> trash.restore(new InMemoryFileSystem(), "../x"));
    }
}
