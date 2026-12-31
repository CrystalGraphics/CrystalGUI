package com.crystalgui.fs.client;

import com.crystalgui.fs.Resource;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.fs.protocol.FsMessages.ChangeKind;
import com.crystalgui.fs.protocol.FsMessages.FileChange;
import com.crystalgui.fs.protocol.FsMessages.TreeEntry;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Set;
import java.util.TreeMap;

/**
 * This client's copy of one project's tree, kept current by the server: listing, looking a file up and walking
 * the whole project cost no request.
 *
 * <pre>{@code
 * workspace.follow("notes").then(copy -> {
 *     for (FsMessages.TreeEntry child : copy.children("")) show(child);
 *     FsMessages.TreeEntry readme = copy.entry("docs/readme.md");   // null if there is none
 * });
 * }</pre>
 *
 * <p>Paths are within the project, {@code ""} being its root. Safe to read from any thread. A file sent before the
 * server had read it has an empty hash, which a later delta fills in.</p>
 *
 * <p>It shows this client's own creates, deletes and moves as soon as they are asked for, and takes them back if the
 * server refuses.</p>
 */
public final class ProjectCopy {

    private final String project;
    private final NavigableMap<String, TreeEntry> entries = new TreeMap<>();
    private String epoch = "";
    private long revision;
    private boolean arrived;
    private int shape;
    /** What is directly inside each folder, as expected; null after a change, and made by the next reader. */
    @Nullable
    private Map<String, List<TreeEntry>> folders;
    /** What this client has asked for and not yet been told of, over {@link #entries}. */
    private final Map<String, Expected> expected = new LinkedHashMap<>();

    private static final class Expected {
        final Object by;
        /** Null: it goes. */
        @Nullable
        final TreeEntry entry;
        boolean confirmed;

        Expected(Object by, @Nullable TreeEntry entry) {
            this.by = by;
            this.entry = entry;
        }
    }

    ProjectCopy(String project) {
        this.project = project;
    }

    public String project() {
        return project;
    }

    /** Whether the first tree has arrived. */
    public synchronized boolean isReady() {
        return arrived;
    }

    synchronized String epoch() {
        return epoch;
    }

    synchronized long revision() {
        return revision;
    }

    @Nullable
    public synchronized TreeEntry entry(String path) {
        Expected change = expected.get(path);
        return change == null ? entries.get(path) : change.entry;
    }

    /**
     * Changes whenever a file or folder appears or goes, and never for a change to one's contents: what a list of
     * names derived from this copy is rebuilt on.
     */
    public synchronized int shape() {
        return shape;
    }

    /** What is directly inside {@code folder}, in path order. */
    public synchronized List<TreeEntry> children(String folder) {
        if (folders == null) {
            folders = new HashMap<>();
            for (TreeEntry each : under("")) {
                int slash = each.path().lastIndexOf('/');
                folders.computeIfAbsent(slash < 0 ? "" : each.path().substring(0, slash), key -> new ArrayList<>())
                        .add(each);
            }
        }
        List<TreeEntry> inside = folders.get(folder);
        return inside == null ? new ArrayList<>() : new ArrayList<>(inside);
    }

    /** Every file and folder, in path order. */
    public synchronized List<TreeEntry> all() {
        return new ArrayList<>(under(""));
    }

    /** Everything under {@code folder}, at any depth, as expected. */
    private Collection<TreeEntry> under(String folder) {
        // '0' follows '/', so the range is exactly the paths that start "folder/"
        NavigableMap<String, TreeEntry> range = folder.isEmpty() ? entries
                : entries.subMap(folder + "/", true, folder + "0", false);
        if (expected.isEmpty()) return range.values();
        NavigableMap<String, TreeEntry> view = new TreeMap<>(range);
        for (Map.Entry<String, Expected> each : expected.entrySet()) {
            if (!folder.isEmpty() && !each.getKey().startsWith(folder + "/")) continue;
            if (each.getValue().entry == null) view.remove(each.getKey());
            else view.put(each.getKey(), each.getValue().entry);
        }
        return view.values();
    }

    /** {@code path} is expected to hold {@code entry}, or to go where it is null. {@code by} names the request. */
    synchronized void expect(Object by, String path, @Nullable TreeEntry entry) {
        expected.put(path, new Expected(by, entry));
        folders = null;
        shape++;
    }

    /** {@code path} and everything under it, as expected. */
    synchronized List<TreeEntry> subtree(String path) {
        List<TreeEntry> out = new ArrayList<>();
        TreeEntry own = entry(path);
        if (own != null) out.add(own);
        out.addAll(under(path));
        return out;
    }

    /** The server did it: kept until the next delta, which says what really happened. */
    synchronized void confirm(Object by) {
        for (Expected each : expected.values()) {
            if (each.by == by) each.confirmed = true;
        }
    }

    synchronized void refuse(Object by) {
        if (expected.values().removeIf(each -> each.by == by)) {
            folders = null;
            shape++;
        }
    }

    /** Takes a delta, and says what it changed; the first tree changes nothing. */
    synchronized List<FileChange> apply(FsMessages.ProjectDelta delta) {
        Map<String, TreeEntry> removed = new LinkedHashMap<>();
        Map<String, String> removedBy = new LinkedHashMap<>();
        if (delta.full()) {
            Set<String> kept = new HashSet<>();
            for (TreeEntry each : delta.entries()) kept.add(each.path());
            for (Map.Entry<String, TreeEntry> each : entries.entrySet()) {
                if (!kept.contains(each.getKey())) removed.put(each.getKey(), each.getValue());
            }
        } else {
            for (FsMessages.Removed each : delta.removed()) {
                TreeEntry had = entries.get(each.path());
                if (had != null) removed.put(each.path(), had);
                removedBy.put(each.path(), each.author());
            }
        }
        for (String path : removed.keySet()) entries.remove(path);

        List<TreeEntry> created = new ArrayList<>();
        List<TreeEntry> modified = new ArrayList<>();
        boolean retyped = false;
        for (TreeEntry each : delta.entries()) {
            TreeEntry had = entries.put(each.path(), each);
            if (had == null) created.add(each);
            else if (differs(had, each)) {
                modified.add(each);
                retyped |= had.directory() != each.directory();
            }
        }
        epoch = delta.epoch();
        revision = delta.revision();
        boolean settled = expected.entrySet().removeIf(each -> each.getValue().confirmed
                || entries.containsKey(each.getKey()) == (each.getValue().entry != null));
        folders = null;
        if (settled || !arrived || !removed.isEmpty() || !created.isEmpty() || retyped) shape++;
        if (!arrived) {
            arrived = true;
            return Collections.emptyList();
        }

        List<FileChange> changes = new ArrayList<>();
        // A removal and a creation of the same bytes is one file moving
        Map<String, String> movable = new LinkedHashMap<>();
        for (Map.Entry<String, TreeEntry> each : removed.entrySet()) {
            if (!each.getValue().hash().isEmpty()) movable.put(each.getValue().hash(), each.getKey());
        }
        for (TreeEntry each : created) {
            String from = each.hash().isEmpty() ? null : movable.remove(each.hash());
            if (from != null) {
                removed.remove(from);
                changes.add(change(each, ChangeKind.RENAMED, at(from)));
            } else {
                changes.add(change(each, ChangeKind.CREATED, ""));
            }
        }
        for (TreeEntry each : modified) changes.add(change(each, ChangeKind.MODIFIED, ""));
        for (Map.Entry<String, TreeEntry> each : removed.entrySet()) {
            changes.add(new FileChange(at(each.getKey()), ChangeKind.DELETED, "", "",
                    removedBy.getOrDefault(each.getKey(), ""), each.getValue().directory()));
        }
        return changes;
    }

    /**
     * Whether the file is no longer what it was. A hash arriving for one sent without is no change, and without both
     * the size and time stand in.
     */
    private static boolean differs(TreeEntry had, TreeEntry now) {
        if (had.directory() != now.directory()) return true;
        if (had.directory()) return false;
        if (!had.hash().isEmpty() && !now.hash().isEmpty()) return !had.hash().equals(now.hash());
        return had.size() != now.size() || had.mtime() != now.mtime();
    }

    /** A write of this client's was accepted: the copy need not wait to be told. */
    synchronized void written(String path, String hash, long size) {
        TreeEntry had = entries.get(path);
        if (had != null && !had.directory()) {
            entries.put(path, new TreeEntry(path, false, size, had.mtime(), hash, had.author()));
            folders = null;
        }
    }

    private FileChange change(TreeEntry entry, ChangeKind kind, String from) {
        return new FileChange(at(entry.path()), kind, entry.hash(), from, entry.author(), entry.directory());
    }

    private String at(String path) {
        return Resource.of(CgPath.of(project, path)).toString();
    }
}
