package com.crystalgui.fs.server;

import com.crystalgui.core.CrystalGuiCore;

import javax.annotation.Nullable;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;

/**
 * The hashes of one project's files, kept between runs: a file whose size and time are unchanged is not read again.
 * Git's index does the same. Confined to the {@link ProjectManager}'s thread.
 *
 * <pre>{@code
 * HashCache hashes = HashCache.at(folder.resolve(projectId));   // HashCache.none() keeps nothing
 * String known = hashes.get("src/Main.java", size, mtime);      // null: read the file
 * hashes.put("src/Main.java", size, mtime, hash);
 * hashes.save();                                                 // writes only if something changed
 * }</pre>
 */
final class HashCache {

    private record Known(long size, long mtime, String hash) {
    }

    @Nullable
    private final Path file;
    private final Map<String, Known> known = new HashMap<>();
    private boolean unsaved;

    private HashCache(@Nullable Path file) {
        this.file = file;
    }

    static HashCache none() {
        return new HashCache(null);
    }

    static HashCache at(Path file) {
        HashCache cache = new HashCache(file);
        cache.load();
        return cache;
    }

    @Nullable
    String get(String path, long size, long mtime) {
        Known had = known.get(path);
        return had != null && had.size() == size && had.mtime() == mtime ? had.hash() : null;
    }

    void put(String path, long size, long mtime, String hash) {
        // A line break would split its own line in the file
        if (hash.isEmpty() || path.indexOf('\n') >= 0 || path.indexOf('\r') >= 0) return;
        Known now = new Known(size, mtime, hash);
        if (!now.equals(known.put(path, now))) unsaved = true;
    }

    void forget(String path) {
        if (known.remove(path) != null) unsaved = true;
    }

    void save() {
        if (file == null || !unsaved) return;
        try {
            Files.createDirectories(file.getParent());
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            try (BufferedWriter out = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                for (Map.Entry<String, Known> each : known.entrySet()) {
                    Known one = each.getValue();
                    out.write(one.hash() + '\t' + one.size() + '\t' + one.mtime() + '\t' + each.getKey() + '\n');
                }
            }
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            unsaved = false;
        } catch (IOException failed) {
            // Only costs the next run its reading
            CrystalGuiCore.LOGGER.debug("[cgui-fs] could not keep the hashes in {}: {}", file, failed.toString());
        }
    }

    private void load() {
        try (BufferedReader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            for (String line = in.readLine(); line != null; line = in.readLine()) {
                String[] parts = line.split("\t", 4);
                if (parts.length == 4) {
                    known.put(parts[3], new Known(Long.parseLong(parts[1]), Long.parseLong(parts[2]), parts[0]));
                }
            }
        } catch (NoSuchFileException first) {
            // Nothing kept yet
        } catch (IOException | NumberFormatException damaged) {
            CrystalGuiCore.LOGGER.debug("[cgui-fs] dropped the hashes in {}: {}", file, damaged.toString());
            known.clear();
        }
    }
}
