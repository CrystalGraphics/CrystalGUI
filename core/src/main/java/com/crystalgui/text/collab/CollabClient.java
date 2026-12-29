package com.crystalgui.text.collab;

import com.crystalgui.text.SelectionModel;
import com.crystalgui.text.Selection;
import com.crystalgui.text.ChangeSet;
import com.crystalgui.text.Rope;
import java.util.List;
import javax.annotation.Nullable;

/**
 * One writer's side of a {@link SharedText}: its own edits show at once, and everyone else's arrive rebased over
 * the ones the server has not accepted yet.
 *
 * <pre>{@code
 * CollabClient collab = new CollabClient(myId, joinedText, joinedVersion);
 * collab.edited(changes);                              // the buffer changed
 * ChangeSet out = collab.send();                       // null while one is in flight
 * if (out != null) server.push(collab.version(), out);
 * buffer.applyForeign(collab.receive(from, updates));  // the server's updates, own ones included
 * }</pre>
 *
 * <p>Ported from {@code @codemirror/collab} ({@code receiveUpdates}), MIT, with what is unconfirmed kept composed:
 * one change in flight and one waiting.</p>
 */
public final class CollabClient {

    private final String id;
    private Rope confirmed;
    private long version;
    @Nullable
    private ChangeSet inflight;
    @Nullable
    private ChangeSet waiting;
    private boolean sent;

    public CollabClient(String id, Rope content, long version) {
        this.id = id;
        this.confirmed = content;
        this.version = version;
    }

    public String id() {
        return id;
    }

    /** The server's version this writer has. */
    public long version() {
        return version;
    }

    /** The text as the server has it, without this writer's unaccepted edits. */
    public Rope confirmed() {
        return confirmed;
    }

    /** Whether every edit made here is in {@link #confirmed}. */
    public boolean isSettled() {
        return inflight == null && waiting == null;
    }

    /** An edit made here. */
    public void edited(ChangeSet changes) {
        if (changes.isEmpty()) return;
        waiting = waiting == null ? changes : waiting.compose(changes);
    }

    /** What to push now, made on {@link #version()}; null while a push is unanswered or there is nothing new. */
    @Nullable
    public ChangeSet send() {
        if (sent) return null;
        if (inflight == null) {
            inflight = waiting;
            waiting = null;
        } else if (waiting != null) {
            // Refused or lost: what has been typed since goes with it
            inflight = inflight.compose(waiting);
            waiting = null;
        }
        sent = inflight != null;
        return inflight;
    }

    /** The push in flight was refused or never answered: {@link #send} offers it again. */
    public void refused() {
        sent = false;
    }

    /**
     * Takes the server's updates from version {@code from}; ones already had are skipped.
     *
     * @return others' edits, as they apply to the text shown here
     * @throws IllegalStateException when updates are missing: join again
     */
    public ChangeSet receive(long from, List<Update> updates) {
        if (from > version) throw new IllegalStateException("updates from " + from + " at version " + version);
        ChangeSet foreign = ChangeSet.empty(shownLength());
        for (int i = (int) (version - from); i < updates.size(); i++) {
            Update update = updates.get(i);
            confirmed = update.changes().apply(confirmed);
            version++;
            if (update.writer().equals(id) && inflight != null) {
                inflight = null;
                sent = false;
                continue;
            }
            ChangeSet theirs = update.changes();
            if (inflight != null) {
                ChangeSet mapped = theirs.map(inflight, true);
                inflight = inflight.map(theirs, false);
                theirs = mapped;
            }
            if (waiting != null) {
                ChangeSet mapped = theirs.map(waiting, true);
                waiting = waiting.map(theirs, false);
                theirs = mapped;
            }
            foreign = foreign.compose(theirs);
        }
        return foreign;
    }

    /** The confirmed text is now the server's at {@code at}: a joiner given the whole text rather than updates. */
    public void restart(long at) {
        this.version = at;
    }

    /** Carets in the confirmed text, moved over what is unconfirmed here. */
    public List<Selection> toShown(List<Selection> confirmedSelections) {
        List<Selection> shown = confirmedSelections;
        if (inflight != null) shown = SelectionModel.mapThrough(shown, inflight);
        if (waiting != null) shown = SelectionModel.mapThrough(shown, waiting);
        return shown;
    }

    private int shownLength() {
        if (waiting != null) return waiting.lengthAfter();
        return inflight != null ? inflight.lengthAfter() : confirmed.length();
    }
}
