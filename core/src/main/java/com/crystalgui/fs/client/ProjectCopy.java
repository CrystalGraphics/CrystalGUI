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
 * <p>Paths are within the project, {@code ""} being its root. Safe to read from any thread.</p>
 */
public final class ProjectCopy {

    private final String project;
    private final NavigableMap<String, TreeEntry> entries = new TreeMap<>();
    private String epoch = "";
    private long revision;
    private boolean arrived;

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
        return entries.get(path);
    }

    /** What is directly inside {@code folder}. */
    public synchronized List<TreeEntry> children(String folder) {
        String prefix = folder.isEmpty() ? "" : folder + "/";
        List<TreeEntry> out = new ArrayList<>();
        Collection<TreeEntry> under = folder.isEmpty() ? entries.values()
                // '0' follows '/', so this is exactly the paths that start "folder/"
                : entries.subMap(prefix, true, folder + "0", false).values();
        for (TreeEntry each : under) {
            if (each.path().indexOf('/', prefix.length()) < 0) out.add(each);
        }
        return out;
    }

    /** Every file and folder, in path order. */
    public synchronized List<TreeEntry> all() {
        return new ArrayList<>(entries.values());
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
        for (TreeEntry each : delta.entries()) {
            TreeEntry had = entries.put(each.path(), each);
            if (had == null) created.add(each);
            else if (had.directory() != each.directory() || !had.hash().equals(each.hash())) modified.add(each);
        }
        epoch = delta.epoch();
        revision = delta.revision();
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

    /** A write of this client's was accepted: the copy need not wait to be told. */
    synchronized void written(String path, String hash, long size) {
        TreeEntry had = entries.get(path);
        if (had != null && !had.directory()) {
            entries.put(path, new TreeEntry(path, false, size, had.mtime(), hash, had.author()));
        }
    }

    private FileChange change(TreeEntry entry, ChangeKind kind, String from) {
        return new FileChange(at(entry.path()), kind, entry.hash(), from, entry.author(), entry.directory());
    }

    private String at(String path) {
        return Resource.of(CgPath.of(project, path)).toString();
    }
}
