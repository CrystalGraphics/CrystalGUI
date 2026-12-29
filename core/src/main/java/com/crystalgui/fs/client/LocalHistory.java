package com.crystalgui.fs.client;

import com.crystalgui.core.async.SerialQueue;
import com.crystalgraphics.storage.config.CgConfigStorage;
import com.crystalgui.fs.Resource;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Objects;
import java.util.function.LongSupplier;

/**
 * <b>What was in this file at each of the last few saves</b> — IntelliJ's Local History, VS Code's
 * {@code workingCopyHistory} behind its Timeline.
 *
 * <h3>Two things it makes possible</h3>
 *
 * <p><b>"Keep mine" is recoverable</b> — a conflict resolved by overwriting would otherwise be the end
 * of the other person's version, with nowhere it survives. And it supplies <b>the merge base</b>: a
 * three-way merge needs the common ancestor, and the last entry before this session's edits is exactly
 * that, on disk rather than in a cache any read could evict.</p>
 *
 * <h3>Client-local, bounded, and skipped for large files</h3>
 *
 * <p>The server has the file; what it does not have is what this client had before. Bounded by count
 * and by age so a person saving a thousand times a day still has a bounded store, and never written
 * for a document above the first size tier — a 50 MB log's history is a way to fill a disk.</p>
 */
public final class LocalHistory {

    /** How many entries are kept per file. VS Code's default is 50; ten covers a working session. */
    public static final int DEFAULT_ENTRIES_PER_FILE = 10;

    /**
     * How many files the store keeps. The entry cap bounds one file; without this the number of
     * <em>files</em> grows with every file ever edited and is never swept.
     */
    public static final int DEFAULT_MAX_FILES = 200;

    /** How old an entry may get. A fortnight, after which it is nobody's working memory. */
    public static final long DEFAULT_MAX_AGE_MILLIS = 14L * 24 * 60 * 60 * 1000;

    /** Above this a file gets no history at all. The first size tier. */
    public static final long MAX_FILE_BYTES = 5L * 1024 * 1024;

    private final CgConfigStorage storage;
    private final LongSupplier clockMillis;
    private final int entriesPerFile;
    private final long maxAgeMillis;
    private final int maxFiles;
    private final SerialQueue writes;

    public LocalHistory(CgConfigStorage storage) {
        this(storage, System::currentTimeMillis, DEFAULT_ENTRIES_PER_FILE, DEFAULT_MAX_AGE_MILLIS);
    }

    public LocalHistory(CgConfigStorage storage, LongSupplier clockMillis, int entriesPerFile,
                        long maxAgeMillis) {
        this(storage, clockMillis, entriesPerFile, maxAgeMillis, DEFAULT_MAX_FILES);
    }

    public LocalHistory(CgConfigStorage storage, LongSupplier clockMillis, int entriesPerFile,
                        long maxAgeMillis, int maxFiles) {
        this(storage, clockMillis, entriesPerFile, maxAgeMillis, maxFiles, SerialQueue.inline());
    }

    LocalHistory(CgConfigStorage storage, SerialQueue writes) {
        this(storage, System::currentTimeMillis, DEFAULT_ENTRIES_PER_FILE, DEFAULT_MAX_AGE_MILLIS,
                DEFAULT_MAX_FILES, writes);
    }

    private LocalHistory(CgConfigStorage storage, LongSupplier clockMillis, int entriesPerFile,
                         long maxAgeMillis, int maxFiles, SerialQueue writes) {
        this.writes = writes;
        this.storage = Objects.requireNonNull(storage, "storage");
        this.clockMillis = clockMillis;
        this.entriesPerFile = Math.max(1, entriesPerFile);
        this.maxAgeMillis = maxAgeMillis;
        this.maxFiles = Math.max(1, maxFiles);
    }

    /**
     * Records what was saved.
     *
     * <p>Called <b>after</b> a successful save, with the bytes that were written — so an entry always
     * describes something the file genuinely held, and never an edit that failed to reach disk.</p>
     */
    public void record(Resource resource, byte[] content) {
        if (!storage.isWritable() || content.length > MAX_FILE_BYTES) return;
        long at = clockMillis.getAsLong();
        writes.run(() -> append(resource, new Entry(at, content)));
    }

    private void append(Resource resource, Entry saved) {
        List<Entry> entries = new ArrayList<>(stored(resource));
        Collections.reverse(entries);
        entries.add(saved);
        prune(entries);
        storage.write(ResourceKeys.nameFor(resource), encode(entries));
        sweepIfOverCap();
    }

    /**
     * Drops the least recently written files once there are more than {@link #maxFiles}.
     *
     * <p>Reads rather than stats: {@link CgConfigStorage} exposes no modification time, and each file
     * already carries its newest entry's timestamp on its last line. Only on the write that crosses the
     * cap, so the read is off the common path — and only correct because this store holds nothing but
     * history, which is what the per-workspace directory bought.</p>
     */
    private void sweepIfOverCap() {
        List<String> names = new ArrayList<>(storage.list());
        if (names.size() <= maxFiles) return;
        // Timestamps FIRST, then sort. A comparator that read the file would be called O(n log n)
        // times and read each file that often; this reads each exactly once.
        Map<String, Long> writtenAt = new HashMap<>();
        for (String name : names) writtenAt.put(name, newestEntryAt(name));
        names.sort(Comparator.comparingLong(writtenAt::get));
        for (int i = 0; i < names.size() - maxFiles; i++) storage.delete(names.get(i));
    }

    /** When this file was last written, from its own last entry. Zero when it cannot be read. */
    private long newestEntryAt(String name) {
        String raw = storage.read(name);
        if (raw == null || raw.isEmpty()) return 0L;
        List<Entry> entries = decode(raw);
        return entries.isEmpty() ? 0L : entries.get(entries.size() - 1).at();
    }

    /** What this file held at each save, newest first. */
    public List<Entry> entriesOf(Resource resource) {
        writes.flush();
        return stored(resource);
    }

    private List<Entry> stored(Resource resource) {
        String raw = storage.read(ResourceKeys.nameFor(resource));
        if (raw == null || raw.isEmpty()) return List.of();
        List<Entry> entries = decode(raw);
        prune(entries);
        List<Entry> newestFirst = new ArrayList<>(entries);
        Collections.reverse(newestFirst);
        return newestFirst;
    }

    /**
     * The version this session started from — <b>the merge base</b>.
     *
     * <p>The newest entry, which is what the file held when it was last in step with this client. A
     * three-way merge of the server's copy and the buffer's needs exactly this, and the workbench used
     * a cache entry that any read could evict.</p>
     */
    @Nullable
    public byte[] mergeBase(Resource resource) {
        List<Entry> entries = entriesOf(resource);
        return entries.isEmpty() ? null : entries.get(0).content();
    }

    /**
     * Follows a file that moved, so a rename does not leave it looking like a file with no past.
     *
     * <p>Entries are filed under the resource, so without this a rename strands them: the renamed file
     * has no history and no merge base, and what was left behind is reclaimed by {@link #sweepIfOverCap}
     * as a cold file rather than by anything that knows it was abandoned.</p>
     *
     * <p><b>Merged when the target already has entries</b> — what a rename that overwrites produces.
     * Those entries are what the overwritten file held, and the overwrite is the moment that content
     * stops existing anywhere else, so dropping them would make the move a second deletion. Both sides
     * are already in time order and the cap still applies afterwards.</p>
     */
    public void rename(Resource from, Resource to) {
        if (from.equals(to) || !storage.isWritable()) return;
        writes.run(() -> move(from, to));
    }

    private void move(Resource from, Resource to) {
        String moving = storage.read(ResourceKeys.nameFor(from));
        if (moving == null || moving.isEmpty()) return;
        List<Entry> merged = new ArrayList<>(decode(moving));
        String existing = storage.read(ResourceKeys.nameFor(to));
        if (existing != null && !existing.isEmpty()) merged.addAll(decode(existing));
        merged.sort(Comparator.comparingLong(Entry::at));
        prune(merged);
        storage.write(ResourceKeys.nameFor(to), encode(merged));
        storage.delete(ResourceKeys.nameFor(from));
    }

    public void forget(Resource resource) {
        writes.run(() -> storage.delete(ResourceKeys.nameFor(resource)));
    }

    /** One save's worth of content. */
    public record Entry(long at, byte[] content) {
    }

    /** Oldest first out, and anything past its age with them. */
    private void prune(List<Entry> entries) {
        long now = clockMillis.getAsLong();
        entries.removeIf(entry -> now - entry.at() > maxAgeMillis);
        while (entries.size() > entriesPerFile) entries.remove(0);
    }

    /**
     * One line per entry: {@code <millis> <base64>}.
     *
     * <p>Whole snapshots rather than deltas against the previous one, which the plan proposed and which
     * is not worth it here: ten entries of a source file is under a megabyte, and a delta chain has a
     * failure mode — one corrupt link loses every entry after it — that a bounded list of snapshots
     * does not. Delta storage is worth revisiting when the cap is raised, not before.</p>
     */
    private static String encode(List<Entry> entries) {
        StringBuilder out = new StringBuilder();
        for (Entry entry : entries) {
            out.append(entry.at()).append(' ')
                    .append(Base64.getEncoder().encodeToString(entry.content())).append('\n');
        }
        return out.toString();
    }

    private static List<Entry> decode(String raw) {
        List<Entry> out = new ArrayList<>();
        for (String line : raw.split("\n")) {
            int space = line.indexOf(' ');
            if (space <= 0) continue;
            try {
                out.add(new Entry(Long.parseLong(line.substring(0, space)),
                        Base64.getDecoder().decode(line.substring(space + 1))));
            } catch (RuntimeException skip) {
                // One unreadable line loses one entry, not the file's whole history.
            }
        }
        return out;
    }
}
