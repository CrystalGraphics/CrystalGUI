package com.crystalgui.fs.server;

import com.crystalgui.fs.CgFileError;
import com.crystalgui.fs.CgFileSystemException;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.provider.CgFileSystem;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import javax.annotation.Nullable;

/**
 * A trash that survives a restart, in a directory of its own.
 *
 * <pre>{@code
 * new WorkspaceService(projects, files, permission, new DiskTrash(projectsDir.resolve(".crystalgui/trash")));
 * }</pre>
 *
 * <p>Each project keeps its newest {@value #MAX_ENTRIES} deletions, for {@value #KEEP_DAYS} days and up to
 * a gigabyte; the newest one is kept whatever its size. A deletion that cannot be written here throws, so
 * nothing is deleted without a copy.</p>
 */
public final class DiskTrash implements WorkspaceTrash {

    /** Deletions kept per project. */
    public static final int MAX_ENTRIES = 200;

    public static final int KEEP_DAYS = 30;

    private static final long MAX_BYTES = 1L << 30;

    private static final String MANIFEST = "entry.json";

    /** What an id from a client may look like: it becomes a folder name. */
    private static final Pattern ID = Pattern.compile("[0-9a-z]+-[0-9]+");

    private final Path root;
    private long counter;

    public DiskTrash(Path root) {
        this.root = root;
    }

    @Override
    public synchronized String capture(CgFileSystem files, CgPath path, String actor) {
        boolean directory = files.stat(path).isDirectory();
        List<TrashItems.Item> items = TrashItems.capture(files, path);
        long now = System.currentTimeMillis();
        String id;
        Path folder;
        do {
            id = Long.toString(now, 36) + "-" + counter++;
            folder = root.resolve(path.project()).resolve(id);
        } while (Files.exists(folder));

        try {
            Files.createDirectories(folder);
            JsonArray names = new JsonArray();
            long size = 0;
            for (int i = 0; i < items.size(); i++) {
                // Numbered blobs, so no name from the project becomes a path in here
                Files.write(folder.resolve(Integer.toString(i)), items.get(i).content());
                size += items.get(i).content().length;
                JsonObject item = new JsonObject();
                item.addProperty("path", items.get(i).relativePath());
                names.add(item);
            }
            JsonObject manifest = new JsonObject();
            manifest.addProperty("path", path.toString());
            manifest.addProperty("actor", actor);
            manifest.addProperty("at", now);
            manifest.addProperty("directory", directory);
            manifest.addProperty("size", size);
            manifest.add("items", names);
            // Written last and moved into place: an entry without one was cut short, and is ignored
            Path part = folder.resolve(MANIFEST + ".part");
            Files.write(part, manifest.toString().getBytes(StandardCharsets.UTF_8));
            Files.move(part, folder.resolve(MANIFEST), StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw failed("could not keep a copy of " + path, e);
        }
        prune(path.project());
        return id;
    }

    @Override
    public synchronized CgPath restore(CgFileSystem files, String id) {
        Path folder = folderOf(id);
        Entry entry = folder == null ? null : read(folder);
        if (entry == null) throw new CgFileSystemException(CgFileError.FILE_NOT_FOUND, "no such trash entry: " + id);
        List<TrashItems.Item> items = new ArrayList<>();
        try {
            int i = 0;
            for (JsonElement item : manifest(folder).getAsJsonArray("items")) {
                items.add(new TrashItems.Item(item.getAsJsonObject().get("path").getAsString(),
                        Files.readAllBytes(folder.resolve(Integer.toString(i++)))));
            }
        } catch (IOException e) {
            throw failed("could not read the copy of " + entry.originalPath(), e);
        }
        TrashItems.restore(files, entry.originalPath(), entry.directory(), items);
        delete(folder);
        return entry.originalPath();
    }

    @Override
    public synchronized boolean purge(String id) {
        Path folder = folderOf(id);
        if (folder == null) return false;
        delete(folder);
        return true;
    }

    @Override
    public synchronized List<Entry> list(String project) {
        List<Entry> found = new ArrayList<>();
        // "" names no project, and would read the root itself
        if (project.isEmpty()) return found;
        for (Path folder : children(root.resolve(project))) {
            Entry entry = read(folder);
            if (entry != null) found.add(entry);
        }
        found.sort(Comparator.comparingLong(Entry::deletedAt).thenComparing(Entry::id).reversed());
        return found;
    }

    private void prune(String project) {
        long oldest = System.currentTimeMillis() - KEEP_DAYS * 24L * 60 * 60 * 1000;
        long bytes = 0;
        List<Entry> entries = list(project);
        for (int i = 0; i < entries.size(); i++) {
            Entry entry = entries.get(i);
            bytes += entry.size();
            if (i > 0 && (i >= MAX_ENTRIES || bytes > MAX_BYTES || entry.deletedAt() < oldest)) purge(entry.id());
        }
    }

    @Nullable
    private Path folderOf(String id) {
        if (!ID.matcher(id).matches()) return null;
        for (Path project : children(root)) {
            Path folder = project.resolve(id);
            if (Files.isRegularFile(folder.resolve(MANIFEST))) return folder;
        }
        return null;
    }

    /** The entry a folder holds, or null when it was cut short or has been damaged. */
    @Nullable
    private static Entry read(Path folder) {
        try {
            JsonObject manifest = manifest(folder);
            return new Entry(folder.getFileName().toString(), CgPath.parse(manifest.get("path").getAsString()),
                    manifest.get("actor").getAsString(), manifest.get("at").getAsLong(),
                    manifest.get("directory").getAsBoolean(), manifest.get("size").getAsLong());
        } catch (IOException | RuntimeException unreadable) {
            return null;
        }
    }

    private static JsonObject manifest(Path folder) throws IOException {
        return new JsonParser()
                .parse(new String(Files.readAllBytes(folder.resolve(MANIFEST)), StandardCharsets.UTF_8))
                .getAsJsonObject();
    }

    private static List<Path> children(Path folder) {
        List<Path> out = new ArrayList<>();
        if (!Files.isDirectory(folder)) return out;
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(folder)) {
            stream.forEach(out::add);
        } catch (IOException e) {
            throw failed("could not read the trash", e);
        }
        return out;
    }

    private static void delete(Path folder) {
        try (Stream<Path> walk = Files.walk(folder)) {
            for (Path path : walk.sorted(Comparator.reverseOrder()).collect(Collectors.toList())) Files.delete(path);
        } catch (IOException e) {
            throw failed("could not empty a trash entry", e);
        }
    }

    /** Never the cause's text in the message: it carries a server-side path, and this reaches a client. */
    private static CgFileSystemException failed(String what, IOException cause) {
        return new CgFileSystemException(CgFileError.UNKNOWN, what, cause);
    }
}
