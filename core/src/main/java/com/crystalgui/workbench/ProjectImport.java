package com.crystalgui.workbench;

import com.crystalgraphics.job.CgJobContext;
import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.core.notify.Notification;
import com.crystalgui.core.notify.Notifications;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.client.FileOperations;
import com.crystalgui.ui.service.TransferPicture;

import javax.annotation.Nullable;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.function.Consumer;

/**
 * Brings files from the player's computer, or a pasted picture, into a project folder. A taken name gets a free one,
 * and each import is one undo step.
 *
 * <pre>{@code
 * ProjectImport.files(workbench, clipboardFiles.files(), folder, added -> {});
 * ProjectImport.picture(workbench, picture, folder, path -> editor.pasteAtCaret("![](" + path.name() + ")"));
 * }</pre>
 *
 * <ul>
 *   <li>Files are copied, never moved off the disk; links among them are not followed.</li>
 *   <li>Past 256 MiB or 10,000 files nothing is imported, and the player is told.</li>
 *   <li>The callback gets the new top-level paths, after the server has answered.</li>
 * </ul>
 */
public final class ProjectImport {

    private static final long MOST_BYTES = 256L << 20;
    private static final int MOST_FILES = 10_000;

    /** One file or folder under the folder copied to: {@code bytes} is null for a folder. */
    private record Item(String path, @Nullable byte[] bytes) {
    }

    private ProjectImport() {
    }

    /** Copies {@code files}, folders and all, into {@code folder}. */
    public static void files(WorkbenchContext workbench, List<Path> files, CgPath folder, Consumer<List<CgPath>> done) {
        JobScheduler.shared()
                .job(CgJobKey.of(new Object(), "import"), CgJobLane.LATENCY, context -> read(files, context))
                .onDone(items -> {
                    if (items == null) {
                        tooMuch();
                        return;
                    }
                    create(workbench, folder, items, done);
                })
                .submit();
    }

    /** Saves {@code picture} into {@code folder} as a PNG. */
    public static void picture(WorkbenchContext workbench, TransferPicture picture, CgPath folder, Consumer<CgPath> done) {
        JobScheduler.shared()
                .job(CgJobKey.of(new Object(), "picture"), CgJobLane.INTERACTIVE, context -> picture.png())
                .onDone(png -> create(workbench, folder, List.of(new Item("image.png", png)), added -> {
                    if (!added.isEmpty()) done.accept(added.get(0));
                }))
                .submit();
    }

    /**
     * Copies {@code files}, folders and all, into {@code folder} of this computer, for a file that is in no project.
     * The callback gets the new top-level names.
     *
     * <pre>{@code
     * ProjectImport.onDisk(clipboardFiles.files(), readme.getParent(), names -> {});
     * }</pre>
     */
    public static void onDisk(List<Path> files, Path folder, Consumer<List<String>> done) {
        JobScheduler.shared()
                .job(CgJobKey.of(new Object(), "import"), CgJobLane.LATENCY, context -> {
                    List<Item> items = read(files, context);
                    return items == null ? null : write(folder, items);
                })
                .onDone(added -> {
                    if (added == null) tooMuch();
                    else done.accept(added);
                })
                .submit();
    }

    /** Saves {@code picture} into {@code folder} of this computer as a PNG; the callback gets its name. */
    public static void onDisk(TransferPicture picture, Path folder, Consumer<String> done) {
        JobScheduler.shared()
                .job(CgJobKey.of(new Object(), "picture"), CgJobLane.INTERACTIVE,
                        context -> {
                            context.progress().begin("Saving picture", 1);
                            return write(folder, List.of(new Item("image.png", picture.png())));
                        })
                .onDone(added -> done.accept(added.get(0)))
                .submit();
    }

    /** Never over a file that is there: a taken name gets a free one. */
    private static List<String> write(Path folder, List<Item> items) throws IOException {
        List<String> taken = new ArrayList<>();
        try (var there = Files.list(folder)) {
            there.forEach(path -> taken.add(path.getFileName().toString()));
        }
        Map<String, String> names = new LinkedHashMap<>();
        for (Item item : items) {
            int slash = item.path().indexOf('/');
            String head = slash < 0 ? item.path() : item.path().substring(0, slash);
            String renamed = names.computeIfAbsent(head, name -> {
                String free = FileOperations.incrementalName(name, taken);
                taken.add(free);
                return free;
            });
            Path path = folder.resolve(renamed + (slash < 0 ? "" : item.path().substring(slash)));
            if (item.bytes() == null) Files.createDirectory(path);
            else Files.write(path, item.bytes(), StandardOpenOption.CREATE_NEW);
        }
        return new ArrayList<>(names.values());
    }

    private static void tooMuch() {
        Notifications.show(Notification.info("Nothing was pasted")
                .withDetail("More than " + (MOST_BYTES >> 20) + " MB or " + MOST_FILES + " files"));
    }

    /** Null when there is more than a paste carries. */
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

    private static void create(WorkbenchContext workbench, CgPath folder, List<Item> items, Consumer<List<CgPath>> done) {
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
            if (!failures.isEmpty()) {
                Notifications.show(Notification.error("Could not paste " + failures.size()
                                + (failures.size() == 1 ? " file" : " files"))
                        .withDetail(failures.get(0).resource().name() + ": " + failures.get(0).error()));
            }
            List<CgPath> added = new ArrayList<>();
            for (String name : to) {
                CgPath path = folder.resolve(name);
                if (failures.stream().noneMatch(failure -> failure.resource().equals(Resource.of(path)))) added.add(path);
            }
            done.accept(added);
        });
    }
}
