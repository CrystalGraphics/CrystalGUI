package com.crystalgui.workbench.explorer;

import com.crystalgraphics.job.CgJobContext;
import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.core.notify.Notification;
import com.crystalgui.core.notify.Notifications;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.ui.service.TransferFiles;
import com.crystalgui.workbench.WorkbenchContext;

import javax.annotation.Nullable;
import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Project files out to the rest of the computer; {@code ProjectImport} brings them in.
 *
 * <p>The files are written to a temporary folder and that is what is copied: a project may be on a server, and a
 * client is never told where one is on disk. So a cut pasted elsewhere leaves the project as it was.</p>
 */
final class ExplorerFiles {

    /** The most one copy carries. */
    private static final long MOST_BYTES = 256L << 20;
    private static final int MOST_FILES = 10_000;
    private static final long ONE_DAY = 24L * 60 * 60 * 1000;

    /** One file or folder under the folder copied to: {@code bytes} is null for a folder. */
    private record Item(String path, @Nullable byte[] bytes) {
    }

    private ExplorerFiles() {
    }

    // ── Out ──────────────────────────────────────────────────────────────────────────────────────

    static void export(WorkbenchContext workbench, ProjectFileTree tree, List<CgPath> paths, Consumer<Object> add) {
        new Export(workbench, tree, paths, add).next();
    }

    /** Reads what was copied, a request at a time, then writes it out on a worker. */
    private static final class Export {
        private final WorkbenchContext workbench;
        private final Consumer<Object> add;
        private final ArrayDeque<Pending> pending = new ArrayDeque<>();
        private final List<Item> items = new ArrayList<>();
        private long bytes;

        private record Pending(CgPath source, String path, boolean folder) {
        }

        Export(WorkbenchContext workbench, ProjectFileTree tree, List<CgPath> paths, Consumer<Object> add) {
            this.workbench = workbench;
            this.add = add;
            for (CgPath path : paths) pending.add(new Pending(path, path.name(), tree.isDirectory(path)));
        }

        void next() {
            Pending next = pending.poll();
            if (next == null) {
                JobScheduler.shared()
                        .job(CgJobKey.of(ExplorerFiles.class, "export"), CgJobLane.LATENCY, context -> write(items, context))
                        .onDone(files -> {
                            if (!files.isEmpty()) add.accept(new TransferFiles(files, false));
                        })
                        .submit();
                return;
            }
            if (items.size() >= MOST_FILES) {
                tooMuch("Copied as paths only");
                return;
            }
            Resource resource = Resource.of(next.source());
            if (next.folder()) {
                items.add(new Item(next.path(), null));
                workbench.workspace().files().list(resource).then(listing -> {
                    for (FsMessages.Entry entry : listing.entries()) {
                        pending.add(new Pending(next.source().resolve(entry.name()),
                                next.path() + "/" + entry.name(), entry.directory()));
                    }
                    next();
                });
            } else {
                workbench.workspace().files().readWhole(resource).then(content -> {
                    bytes += content.bytes().length;
                    if (bytes > MOST_BYTES) {
                        tooMuch("Copied as paths only");
                        return;
                    }
                    items.add(new Item(next.path(), content.bytes()));
                    next();
                });
            }
        }
    }

    /** The top-level files written, for the clipboard. */
    private static List<Path> write(List<Item> items, CgJobContext context) throws IOException {
        Path home = Paths.get(System.getProperty("java.io.tmpdir"), "crystalgui-clipboard");
        Files.createDirectories(home);
        deleteOld(home);
        Path folder = Files.createTempDirectory(home, "copy-");
        List<Path> top = new ArrayList<>();
        context.progress().begin("Copying files", items.size());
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

    private static void tooMuch(String result) {
        Notifications.show(Notification.info(result)
                .withDetail("More than " + (MOST_BYTES >> 20) + " MB or " + MOST_FILES + " files"));
    }
}
