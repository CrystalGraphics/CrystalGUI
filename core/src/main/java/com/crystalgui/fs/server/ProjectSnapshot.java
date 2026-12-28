package com.crystalgui.fs.server;

import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.fs.CgFileError;
import com.crystalgui.fs.CgFileSystemException;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.project.Excludes;
import com.crystalgui.fs.project.WorkspaceProject;
import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.fs.provider.CgFileEntry;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

/**
 * One project's tree as last read: every file with its content hash, and a revision that says what changed since
 * another. Confined to the {@link ProjectManager}'s thread.
 */
final class ProjectSnapshot {

    private static final int MAX_DEPTH = 32;
    private static final int MAX_ENTRIES = 100_000;
    /** Removals remembered; a client further behind than this is sent the whole tree. */
    private static final int MAX_REMOVALS = 4096;
    private static final int HASH_PIECE = 1 << 18;

    private record Node(boolean directory, long size, long mtime, String hash, long revision, String author) {
    }

    private record Removal(long revision, String author) {
    }

    private final WorkspaceService files;
    private final WorkspaceProject project;
    private final Excludes excludes;

    /** By path within the project; a TreeMap, so a folder's contents are the range under {@code folder/}. */
    private final NavigableMap<String, Node> nodes = new TreeMap<>();
    /** Oldest first: a path is re-inserted when it goes again. */
    private final Map<String, Removal> removals = new LinkedHashMap<>();

    /** Says which run of the server a revision belongs to. */
    private final String epoch = UUID.randomUUID().toString();
    private long revision;
    private long horizon;
    private boolean changed;

    ProjectSnapshot(WorkspaceService files, WorkspaceProject project) {
        this.files = files;
        this.project = project;
        this.excludes = Excludes.of(project.excludes());
    }

    long revision() {
        return revision;
    }

    String epoch() {
        return epoch;
    }

    /** Reads {@code path} (within the project, {@code ""} for all of it) and everything under it again. */
    void sync(String path, String author, boolean rehash) {
        for (String segment : path.split("/")) {
            if (!segment.isEmpty() && excludes.excludes(segment)) return;
        }
        changed = false;
        CgPath at = CgPath.of(project.id(), path);
        CgFileEntry entry;
        try {
            entry = files.stat(WorkspaceActor.LOCAL, at);
        } catch (CgFileSystemException failed) {
            if (failed.getError() == CgFileError.FILE_NOT_FOUND) remove(path, author);
            finishBatch();
            return;
        }
        if (!path.isEmpty()) putParents(path, author);
        walk(path, entry, author, rehash, 0);
        finishBatch();
    }

    private void finishBatch() {
        if (changed) revision++;
    }

    /** A new file may arrive before anything says its folders exist. */
    private void putParents(String path, String author) {
        for (int slash = path.indexOf('/'); slash >= 0; slash = path.indexOf('/', slash + 1)) {
            String parent = path.substring(0, slash);
            Node known = nodes.get(parent);
            if (known == null || !known.directory()) put(parent, new Node(true, 0L, 0L, "", revision + 1, author));
        }
    }

    private void walk(String path, CgFileEntry entry, String author, boolean rehash, int depth) {
        if (!entry.isDirectory()) {
            putFile(path, entry, author, rehash);
            return;
        }
        if (!path.isEmpty()) {
            Node known = nodes.get(path);
            if (known == null || !known.directory()) {
                put(path, new Node(true, 0L, entry.mtime(), "", revision + 1, author));
            }
        }
        if (depth >= MAX_DEPTH) return;
        List<CgFileEntry> children;
        try {
            children = files.manifest(WorkspaceActor.LOCAL, CgPath.of(project.id(), path));
        } catch (RuntimeException unreadable) {
            CrystalGuiCore.LOGGER.warn("[cgui-fs] could not list {}:{}: {}", project.id(), path,
                    unreadable.getMessage());
            return;
        }
        Set<String> present = new HashSet<>();
        String prefix = path.isEmpty() ? "" : path + "/";
        for (CgFileEntry child : children) {
            if (nodes.size() >= MAX_ENTRIES) {
                CrystalGuiCore.LOGGER.warn("[cgui-fs] {} has more than {} entries; the rest are not sent",
                        project.id(), MAX_ENTRIES);
                break;
            }
            present.add(prefix + child.name());
            walk(prefix + child.name(), child, author, rehash, depth + 1);
        }
        List<String> gone = new ArrayList<>();
        for (String known : under(path).keySet()) {
            if (known.indexOf('/', prefix.length()) < 0 && !present.contains(known)) gone.add(known);
        }
        for (String each : gone) remove(each, author);
    }

    private NavigableMap<String, Node> under(String path) {
        // '0' follows '/', so this is exactly the paths that start "path/"
        return path.isEmpty() ? nodes : nodes.subMap(path + "/", true, path + "0", false);
    }

    private void putFile(String path, CgFileEntry entry, String author, boolean rehash) {
        Node known = nodes.get(path);
        boolean wasFile = known != null && !known.directory();
        if (wasFile && !rehash && known.size() == entry.size() && known.mtime() == entry.mtime()
                && !known.hash().isEmpty()) {
            return;
        }
        if (known != null && known.directory()) remove(path, author);
        String hash = hash(path, entry.size());
        if (wasFile && known.hash().equals(hash) && known.size() == entry.size()) {
            // Touched and not changed: nobody needs telling
            nodes.put(path, new Node(false, entry.size(), entry.mtime(), hash, known.revision(), known.author()));
            return;
        }
        put(path, new Node(false, entry.size(), entry.mtime(), hash, revision + 1, author));
    }

    private void put(String path, Node node) {
        nodes.put(path, node);
        removals.remove(path);
        changed = true;
    }

    private void remove(String path, String author) {
        if (path.isEmpty()) {
            for (String each : new ArrayList<>(nodes.keySet())) forget(each, author);
            return;
        }
        for (String each : new ArrayList<>(under(path).keySet())) forget(each, author);
        if (nodes.containsKey(path)) forget(path, author);
    }

    private void forget(String path, String author) {
        nodes.remove(path);
        removals.remove(path);
        removals.put(path, new Removal(revision + 1, author));
        changed = true;
        Iterator<Removal> oldest = removals.values().iterator();
        while (removals.size() > MAX_REMOVALS && oldest.hasNext()) {
            horizon = oldest.next().revision();
            oldest.remove();
        }
    }

    /** Empty when the file cannot be read, which the next sweep tries again. */
    private String hash(String path, long size) {
        CgPath at = CgPath.of(project.id(), path);
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            long offset = 0;
            while (offset < size) {
                byte[] piece = files.readRange(WorkspaceActor.LOCAL, at, offset, HASH_PIECE);
                if (piece.length == 0) break;
                digest.update(piece);
                offset += piece.length;
            }
            byte[] sum = digest.digest();
            StringBuilder out = new StringBuilder(32);
            for (int i = 0; i < 16; i++) {
                out.append(Character.forDigit((sum[i] >> 4) & 0xF, 16)).append(Character.forDigit(sum[i] & 0xF, 16));
            }
            return out.toString();
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        } catch (RuntimeException unreadable) {
            CrystalGuiCore.LOGGER.debug("[cgui-fs] could not hash {}: {}", at, unreadable.getMessage());
            return "";
        }
    }

    /** What a client at {@code since} of {@code knownEpoch} is missing: the whole tree if it cannot be told. */
    FsMessages.ProjectDelta delta(String knownEpoch, long since) {
        boolean full = !epoch.equals(knownEpoch) || since < horizon || since > revision;
        List<FsMessages.TreeEntry> entries = new ArrayList<>();
        for (Map.Entry<String, Node> each : nodes.entrySet()) {
            Node node = each.getValue();
            if (full || node.revision() > since) {
                entries.add(new FsMessages.TreeEntry(each.getKey(), node.directory(), node.size(), node.mtime(),
                        node.hash(), node.author()));
            }
        }
        List<FsMessages.Removed> removed = new ArrayList<>();
        if (!full) {
            for (Map.Entry<String, Removal> each : removals.entrySet()) {
                if (each.getValue().revision() > since) {
                    removed.add(new FsMessages.Removed(each.getKey(), each.getValue().author()));
                }
            }
        }
        return new FsMessages.ProjectDelta(project.id(), epoch, revision, full, entries, removed);
    }
}
