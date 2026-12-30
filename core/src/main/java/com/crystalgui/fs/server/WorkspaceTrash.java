package com.crystalgui.fs.server;

import com.crystalgui.fs.CgFileError;
import com.crystalgui.fs.CgFileSystemException;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.provider.CgFileSystem;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

/**
 * Where deleted files go, so a delete is recoverable.
 *
 * <h3>Outside the project, and the client never sees a path into it</h3>
 *
 * <p>{@code .trash/} under the project root fails four ways, any one of them fatal: every other actor on a
 * shared workspace sees it; it ships, because a project directory here is a resource pack or a datapack;
 * it changes the project's content for anything hashing or manifesting it; and the project may be
 * {@code READONLY}. VS Code delegates to the OS trash, IntelliJ keeps Local History in its own system
 * directory, Unity uses the OS trash — not one of them puts it in the project.</p>
 *
 * <p>So this is server-side storage reached only through opaque ids. The client asks for a deletion and
 * gets one; whether the bytes survive is a <b>policy the service applies</b>, and deliberately absent from
 * the protocol. That is also why {@code fs.delete} did not have to change to gain a trash.</p>
 *
 * <h3>An entry is a snapshot, not a file</h3>
 *
 * <p>One shape covers a file and a directory: {@link Entry} carries a list of {@link Item}s, each a path
 * relative to what was deleted. A single file is one item with an empty relative path. Restoring replays
 * them. Without that, deleting a folder would need a second mechanism — and the second mechanism is the
 * one that gets it wrong, because it is exercised a tenth as often.</p>
 */
public interface WorkspaceTrash {

    /**
     * One deletion. {@code actor} matters because a shared workspace will be asked who deleted this.
     *
     * @param deletedAt milliseconds since the epoch
     * @param size      the bytes kept
     */
    record Entry(String id, CgPath originalPath, String actor, long deletedAt, boolean directory, long size) {
    }

    /**
     * Discards everything — delete really deletes.
     *
     * <p>Explicit rather than a null, so a host that wants no recovery has said so. A workspace with no
     * trash is a legitimate configuration; one that silently acquired no trash because a field defaulted
     * to null is a data-loss bug waiting for its first user.</p>
     */
    WorkspaceTrash NONE = new WorkspaceTrash() {
        @Override
        public String take(CgFileSystem files, CgPath path, String actor) {
            files.delete(path, true);
            return null;
        }

        @Override
        public CgPath restore(CgFileSystem files, String id) {
            throw new CgFileSystemException(CgFileError.FILE_NOT_FOUND, "no trash: " + id);
        }

        @Override
        public boolean purge(String id) {
            return false;
        }

        @Override
        public List<Entry> list(String project) {
            return List.of();
        }
    };

    /**
     * Removes {@code path} and everything under it from {@code files}, keeping it here.
     *
     * @return the id to {@link #restore} it by, or null when nothing was kept
     */
    @Nullable
    String take(CgFileSystem files, CgPath path, String actor);

    /**
     * Writes an entry back where it came from and forgets it.
     *
     * @return the path restored to
     * @throws CgFileSystemException if the id is unknown, or something is already in the way
     */
    CgPath restore(CgFileSystem files, String id);

    /** Destroys an entry for good. False if it was not there. */
    boolean purge(String id);

    /** Everything recoverable for one project, newest first. */
    List<Entry> list(String project);

    /** Drops what is too old or too much to keep. After a delete has been answered: it may read every entry. */
    default void expire(String project) {
    }

    /**
     * Keeps deletions for as long as the process runs, bounded by count. For a workspace whose files are no
     * more durable than that; a served directory uses {@link DiskTrash}.
     */
    final class InMemory implements WorkspaceTrash {

        /** How many deletions are kept. Oldest goes first, per project. */
        public static final int DEFAULT_LIMIT = 64;

        private final Map<String, Entry> entries = new LinkedHashMap<>();
        private final Map<String, List<TrashItems.Item>> contents = new LinkedHashMap<>();
        private final int limit;
        private long nextId;

        public InMemory() {
            this(DEFAULT_LIMIT);
        }

        public InMemory(int limit) {
            this.limit = Math.max(1, limit);
        }

        @Override
        public String take(CgFileSystem files, CgPath path, String actor) {
            boolean directory = files.stat(path).isDirectory();
            List<TrashItems.Item> items = TrashItems.capture(files, path);
            long size = 0;
            for (TrashItems.Item item : items) size += item.content().length;

            String id = "trash-" + (nextId++);
            entries.put(id, new Entry(id, path, actor, System.currentTimeMillis(), directory, size));
            contents.put(id, items);
            files.delete(path, true);
            evictOldest(path.project());
            return id;
        }

        @Override
        public CgPath restore(CgFileSystem files, String id) {
            Entry entry = entries.get(id);
            if (entry == null) {
                throw new CgFileSystemException(CgFileError.FILE_NOT_FOUND, "no such trash entry: " + id);
            }
            TrashItems.restore(files, entry.originalPath(), entry.directory(), contents.get(id));
            purge(id);
            return entry.originalPath();
        }

        @Override
        public boolean purge(String id) {
            contents.remove(id);
            return entries.remove(id) != null;
        }

        @Override
        public List<Entry> list(String project) {
            List<Entry> found = new ArrayList<>();
            for (Entry entry : entries.values()) {
                if (entry.originalPath().project().equals(project)) found.add(entry);
            }
            java.util.Collections.reverse(found);   // newest first: what you just deleted is what you want
            return found;
        }

        private void evictOldest(String project) {
            List<String> ids = new ArrayList<>();
            for (Entry entry : entries.values()) {
                if (entry.originalPath().project().equals(project)) ids.add(entry.id());
            }
            for (int i = 0; ids.size() - i > limit; i++) purge(ids.get(i));
        }
    }
}
