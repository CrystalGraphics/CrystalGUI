package com.crystalgui.workbench.explorer;

import com.crystalgraphics.job.CgJobContext;
import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.core.notify.Notification;
import com.crystalgui.core.notify.Notifications;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.client.FileOperations;
import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.ui.service.TransferFiles;
import com.crystalgui.ui.service.TransferPicture;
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
 * Project files to and from the rest of the computer.
 *
 * <p>Out, the files are written to a temporary folder and that is what is copied: a project may be on a server, and a
 * client is never told where one is on disk. So a cut pasted elsewhere leaves the project as it was. In, files are
 * copied, never moved off the player's disk.</p>
 */
final class ExplorerFiles {

    /** The most one copy carries either way. */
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

    // ── In ───────────────────────────────────────────────────────────────────────────────────────

    /** Copies {@code files}, folders and all, into {@code folder}, as one undo step. */
    static void importInto(WorkbenchContext workbench, ProjectFileTree tree, List<Path> files, CgPath folder) {
        JobScheduler.shared()
                .job(CgJobKey.of(tree, "import " + folder), CgJobLane.LATENCY, context -> read(files, context))
                .onDone(items -> {
                    if (items == null) tooMuch("Nothing was pasted");
                    else create(workbench, folder, items);
                })
                .submit();
    }

    /** Saves a pasted picture into {@code folder} as a PNG. */
    static void importPicture(WorkbenchContext workbench, ProjectFileTree tree, TransferPicture picture, CgPath folder) {
        JobScheduler.shared()
                .job(CgJobKey.of(tree, "picture " + folder), CgJobLane.INTERACTIVE, context -> picture.png())
                .onDone(png -> create(workbench, folder, List.of(new Item("image.png", png))))
                .submit();
    }

    /** Null when there is more than a paste carries. Links are not followed. */
    @Nullable
    private static List<Item> read(List<Path> files, CgJobContext context) throws IOException {
        List<Item> items = new ArrayList<>();
        List<Path> sources = new ArrayList<>();
        long bytes = 0;
        for (Path file : files) {
            Path parent = file.toAbsolutePath().getParent();
            // A drive or a share has no name of its own to copy as
            if (parent == null) continue;
            List<Path> found = new ArrayList<>();
            try (var walk = Files.walk(file)) {
                walk.limit(MOST_FILES + 1L).forEach(found::add);
            }
            for (Path path : found) {
                BasicFileAttributes attributes = Files.readAttributes(path, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
                if (!attributes.isRegularFile() && !attributes.isDirectory()) continue;
                bytes += attributes.isRegularFile() ? attributes.size() : 0;
                String relative = parent.relativize(path.toAbsolutePath()).toString().replace('\\', '/');
                items.add(new Item(relative, attributes.isDirectory() ? null : new byte[0]));
                sources.add(path);
                if (items.size() > MOST_FILES || bytes > MOST_BYTES) return null;
            }
        }
        context.progress().begin("Reading files", items.size());
        for (int i = 0; i < items.size(); i++) {
            context.throwIfCancelled();
            if (items.get(i).bytes() != null) {
                items.set(i, new Item(items.get(i).path(), Files.readAllBytes(sources.get(i))));
            }
            context.progress().advance(i + 1);
        }
        return items;
    }

    private static void create(WorkbenchContext workbench, CgPath folder, List<Item> items) {
        List<String> taken = new ArrayList<>();
        for (CgPath child : workbench.projects().children(folder)) taken.add(child.name());
        // A top-level name already there takes a free one, and everything under it follows
        List<String> from = new ArrayList<>();
        List<String> to = new ArrayList<>();
        for (Item item : items) {
            if (item.path().indexOf('/') >= 0) continue;
            String name = FileOperations.incrementalName(item.path(), taken);
            taken.add(name);
            from.add(item.path());
            to.add(name);
        }
        workbench.workspace().files().batch("paste files", batch -> {
            for (Item item : items) {
                int slash = item.path().indexOf('/');
                String head = slash < 0 ? item.path() : item.path().substring(0, slash);
                String renamed = to.get(from.indexOf(head)) + (slash < 0 ? "" : item.path().substring(slash));
                Resource resource = Resource.of(folder.resolve(renamed));
                if (item.bytes() == null) batch.mkdir(resource);
                else batch.create(resource, item.bytes());
            }
        }).then(result -> {
            List<FileOperations.Failure> failures = result.failures();
            if (failures.isEmpty()) return;
            Notifications.show(Notification.error("Could not paste " + failures.size()
                            + (failures.size() == 1 ? " file" : " files"))
                    .withDetail(failures.get(0).resource().name() + ": " + failures.get(0).error()));
        });
    }

    private static void tooMuch(String result) {
        Notifications.show(Notification.info(result)
                .withDetail("More than " + (MOST_BYTES >> 20) + " MB or " + MOST_FILES + " files"));
    }
}
