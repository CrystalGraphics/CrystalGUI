package com.crystalgui.headless;

import com.crystalgui.fs.project.ProjectFolders;
import com.crystalgui.fs.project.WorkspaceProject;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;

import static org.junit.Assert.*;

/** A folder of the player's own, listed as a project: nothing done to the project may touch it. */
public class OpenedFolderTest {

    @Rule
    public final TemporaryFolder temporary = new TemporaryFolder();

    private Path own;
    private Path base;
    private ProjectFolders folders;

    private WorkspaceProject open() throws IOException {
        base = temporary.newFolder("projects").toPath();
        own = temporary.newFolder("My Notes").toPath().toRealPath();
        Files.write(own.resolve("a.md"), new byte[] {'a'});
        folders = new ProjectFolders(base, Collections.<String>emptyList());
        return folders.open(own);
    }

    @Test
    public void itIsListedWhereItIsAndAfterARestart() throws IOException {
        WorkspaceProject opened = open();
        assertEquals("my-notes", opened.id());
        assertEquals(own, opened.root());
        assertEquals("my-notes", folders.open(own).id());

        ProjectFolders again = new ProjectFolders(base, Collections.<String>emptyList());
        assertEquals(1, again.projects().size());
        assertTrue(again.isOpened("my-notes"));
    }

    @Test
    public void renamingAndDeletingLeaveTheFolderAsItWas() throws IOException {
        open();
        assertEquals("Ideas", folders.rename("my-notes", "Ideas").info().displayName());
        folders.delete("my-notes");

        assertTrue(folders.projects().isEmpty());
        File[] left = own.toFile().listFiles();
        assertNotNull(left);
        assertEquals(1, left.length);
        assertEquals("a.md", left[0].getName());
    }

    @Test
    public void itNeverTakesTheIdOfAProjectMadeHere() throws IOException {
        open();
        assertThrows(RuntimeException.class, () -> folders.create("My Notes", false, false));
        Files.createDirectories(base.resolve("my-notes"));   // put there by hand
        assertEquals(1, folders.projects().size());
        assertFalse(folders.isOpened("my-notes"));
    }
}
