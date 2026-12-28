package com.crystalgui.workbench;

import com.crystalgraphics.job.CgJobContext;

import javax.annotation.Nullable;
import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;

/**
 * Temporary files for the clipboard, so another program can take what only this one holds: a project's file, or a
 * picture's. They are kept for a day.
 *
 * <pre>{@code
 * List<Path> files = ClipboardFiles.write(List.of(new ClipboardFiles.Item("wolf.png", bytes)), context);   // on a job
 * UiClipboard.process().put(TransferData.of(new TransferFiles(files, false)));
 * }</pre>
 */
public final class ClipboardFiles {

    private static final long ONE_DAY = 24L * 60 * 60 * 1000;

    /** One file or folder, by its path under the copy: {@code bytes} is null for a folder. */
    public record Item(String path, @Nullable byte[] bytes) {
    }

    private ClipboardFiles() {
    }

    /** Writes {@code items}, parents before children, and answers the top-level files. */
    public static List<Path> write(List<Item> items, CgJobContext context) throws IOException {
        Path home = Paths.get(System.getProperty("java.io.tmpdir"), "crystalgui-clipboard");
        Files.createDirectories(home);
        deleteOld(home);
        Path folder = Files.createTempDirectory(home, "copy-");
        List<Path> top = new ArrayList<>();
        int done = 0;
        for (Item item : items) {
            context.throwIfCancelled();
            Path target = folder.resolve(item.path()).normalize();
            // A name from a server is not trusted to stay inside
            if (!target.startsWith(folder)) continue;
            if (item.bytes() == null) Files.createDirectories(target);
            else Files.write(target, item.bytes());
            if (target.getParent().equals(folder)) top.add(target);
            context.progress().advance(++done);
        }
        return top;
    }

    /** Copies from earlier days: a paste may still want today's. */
    private static void deleteOld(Path home) throws IOException {
        long cutoff = System.currentTimeMillis() - ONE_DAY;
        List<Path> old = new ArrayList<>();
        try (var copies = Files.newDirectoryStream(home, "copy-*")) {
            for (Path copy : copies) {
                if (Files.getLastModifiedTime(copy, LinkOption.NOFOLLOW_LINKS).toMillis() < cutoff) old.add(copy);
            }
        }
        for (Path copy : old) {
            Files.walkFileTree(copy, new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) throws IOException {
                    Files.delete(file);
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult postVisitDirectory(Path directory, @Nullable IOException e) throws IOException {
                    Files.delete(directory);
                    return FileVisitResult.CONTINUE;
                }
            });
        }
    }
}
