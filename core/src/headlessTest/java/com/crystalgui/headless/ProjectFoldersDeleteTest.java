package com.crystalgui.headless;

import com.crystalgui.fs.project.ProjectFolders;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardWatchEventKinds;
import java.nio.file.WatchService;
import java.util.List;

import static org.junit.Assert.assertFalse;

public class ProjectFoldersDeleteTest {

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    /** A watcher on a folder inside the project, closed a moment after the delete starts, as live reload's is. */
    @Test
    public void aProjectWatchedInsideIsDeletedOnceItIsLetGo() throws Exception {
        ProjectFolders folders = new ProjectFolders(folder.getRoot().toPath(), List.of());
        String id = folders.create("Alpha", true, false).id();
        Path project = folder.getRoot().toPath().resolve(id);
        WatchService watch = FileSystems.getDefault().newWatchService();
        Files.createDirectories(project.resolve("src/main/resources"))
                .register(watch, StandardWatchEventKinds.ENTRY_MODIFY);
        Thread letsGo = new Thread(() -> {
            try {
                Thread.sleep(200);
                watch.close();
            } catch (InterruptedException | IOException ignored) {
                // The delete below then fails, which is the report
            }
        });
        letsGo.start();

        folders.delete(id);

        assertFalse(Files.exists(project));
        letsGo.join();
    }
}
