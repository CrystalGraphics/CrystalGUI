package com.crystalgui.text.collab;

import com.crystalgui.text.ChangeSet;
import com.crystalgui.text.Rope;
import com.crystalgui.text.diff.TextDiff;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import javax.annotation.Nullable;

/**
 * The authority for one text that several people edit: its content, its version, and what is saved.
 *
 * <pre>{@code
 * SharedText text = new SharedText(Rope.of("hello"));
 * if (text.push(version, changes, "alice")) broadcast(version, changes);   // else: alice rebases and sends again
 * text.diskChanged(Rope.of(onDisk));    // another writer's edit, merged around the unsaved ones
 * text.saved();                         // the content is now what is on disk
 * }</pre>
 *
 * <p>A change is accepted only against the current version, so every writer sees one order. Text is LF only; the
 * line ending is the file's business.</p>
 */
public final class SharedText {

    /** The writer of a change that came from the disk. */
    public static final String DISK = "";

    /** How many updates are kept for a writer catching up; one further behind takes the whole text. */
    private static final int KEPT = 1000;

    private Rope content;
    private Rope saved;
    private long version;
    /** From {@link #saved} to {@link #content}. */
    private ChangeSet unsaved;
    private final Deque<Update> log = new ArrayDeque<>();

    public SharedText(Rope saved) {
        this(saved, saved);
    }

    /** A text with edits that were never saved, over what is on disk. */
    public SharedText(Rope saved, Rope content) {
        this.saved = saved;
        this.content = content;
        this.unsaved = TextDiff.changes(saved.toString(), content.toString());
    }

    public Rope content() {
        return content;
    }

    /** What is on disk. */
    public Rope savedContent() {
        return saved;
    }

    public long version() {
        return version;
    }

    public boolean isDirty() {
        return content.length() != saved.length() || !content.toString().equals(saved.toString());
    }

    /** Applies {@code changes}, made at {@code at}. False, and nothing happens, unless that is the current version. */
    public boolean push(long at, ChangeSet changes, String writer) {
        if (at != version || changes.lengthBefore() != content.length()) return false;
        apply(new Update(writer, changes));
        unsaved = unsaved.compose(changes);
        return true;
    }

    /** What a writer at {@code since} is missing, or null when that is no longer kept. */
    @Nullable
    public List<Update> since(long since) {
        long missing = version - since;
        if (missing < 0 || missing > log.size()) return null;
        List<Update> all = new ArrayList<>(log);
        return new ArrayList<>(all.subList(all.size() - (int) missing, all.size()));
    }

    /**
     * The file changed on disk: the difference is applied as another writer's edit, keeping what is unsaved.
     *
     * @return the update to send everyone, or null when the text didn't move
     */
    @Nullable
    public Update diskChanged(Rope disk) {
        if (disk.toString().equals(saved.toString())) return null;
        ChangeSet outside = TextDiff.changes(saved.toString(), disk.toString());
        ChangeSet here = outside.map(unsaved, false);
        unsaved = unsaved.map(outside, true);
        saved = disk;
        if (here.isEmpty()) return null;
        Update update = new Update(DISK, here);
        apply(update);
        return update;
    }

    /** The content has just been written to disk. */
    public void saved() {
        saved = content;
        unsaved = ChangeSet.empty(content.length());
    }

    /** Throws the unsaved edits away, as an edit everyone gets; null when there are none. */
    @Nullable
    public Update revert() {
        if (!isDirty()) return null;
        Update update = new Update(DISK, TextDiff.changes(content.toString(), saved.toString()));
        apply(update);
        unsaved = ChangeSet.empty(content.length());
        return update;
    }

    private void apply(Update update) {
        content = update.changes().apply(content);
        version++;
        log.addLast(update);
        if (log.size() > KEPT) log.removeFirst();
    }
}
