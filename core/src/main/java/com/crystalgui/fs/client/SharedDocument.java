package com.crystalgui.fs.client;

import com.crystalgui.text.Selection;
import com.crystalgui.text.PeerSelection;
import com.crystalgraphics.job.reply.CgReply;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.document.Document;
import com.crystalgui.document.TextDocumentModel;
import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.fs.protocol.FsMethod;
import com.crystalgui.fs.protocol.FsMethods;
import com.crystalgui.text.ChangeSet;
import com.crystalgui.text.Rope;
import com.crystalgui.text.TextBuffer;
import com.crystalgui.text.collab.CollabClient;
import com.crystalgui.text.collab.SharedText;
import com.crystalgui.text.collab.Update;
import com.crystalgui.text.diff.TextDiff;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * One open text document kept in step with the server's {@link SharedText}: what is typed here goes to it, what
 * others type arrives in the buffer, and the document is modified while the server's text is unsaved.
 *
 * <p>Usable as soon as it is made: edits before the server has answered go up afterwards. Its document's sequence
 * only.</p>
 */
final class SharedDocument {

    private final WorkspaceClient workspace;
    private final Document document;
    private final TextBuffer buffer;
    private final String writer = UUID.randomUUID().toString();
    private final Consumer<SharedDocument> onMoved;
    /** Something was typed here that the server may not have yet. Only then is the backup this document's. */
    boolean typed;
    private final Connection edits;
    private final Connection carets;
    /** Where this user is, not yet told to the others. */
    private List<Selection> moved;
    private final List<Runnable> whenSettled = new ArrayList<>();

    private CollabClient collab;
    private String epoch = "";
    private boolean joined;
    private boolean serverDirty;
    private boolean applying;
    private boolean left;
    /** Set when its user closed it choosing to throw the unsaved edits away. */
    boolean discard;

    /**
     * @param onMoved run whenever what is unsent or unsaved changes
     */
    SharedDocument(WorkspaceClient workspace, Document document, TextDocumentModel model,
                   Consumer<SharedDocument> onMoved) {
        this.workspace = workspace;
        this.document = document;
        this.buffer = model.buffer();
        this.onMoved = onMoved;
        this.collab = new CollabClient(writer, Rope.of(buffer.toString()), 0);
        this.edits = buffer.onChanged.connect(change -> {
            if (applying) return;
            collab.edited(change);
            typed = true;
            send();
            moved();
        });
        this.carets = buffer.onSelectionsPublished.connect(selections -> {
            moved = selections;
            sendCarets();
        });
        document.setDirtyCheck(() -> serverDirty || !collab.isSettled());
        join(document.etag() == null ? "" : document.etag());
    }

    /** Whether the server has answered and every edit made here has reached it. */
    boolean isSettled() {
        return joined && collab.isSettled();
    }

    /** Runs {@code task} once every edit made here is the server's, now if it already is. */
    void whenSettled(Runnable task) {
        if (isSettled()) task.run();
        else whenSettled.add(task);
    }

    /** Leaves once what was typed has arrived. */
    void close() {
        whenSettled(this::leave);
    }

    /** Stops now: the document is plain again, judged by its own versions. */
    void leave() {
        if (left) return;
        left = true;
        edits.disconnect();
        carets.disconnect();
        buffer.clearPeers();
        document.setDirtyCheck(null);
        ask(FsMethods.TEXT_LEAVE, new FsMessages.TextLeaveRequest(path(), writer, discard));
        // What waited for the server goes ahead without it
        runWaiting();
    }

    Document document() {
        return document;
    }

    boolean hasLeft() {
        return left;
    }

    /** Joins again, or catches up: after a reconnect or a rename. */
    void rejoin() {
        if (left) return;
        joined = false;
        buffer.clearPeers();
        join("");
    }

    void receive(FsMessages.TextPeer peer) {
        if (left || !joined || !peer.epoch().equals(epoch) || peer.writer().equals(writer)) return;
        // Ordered after the updates it was made on; anything else is from before a rejoin
        if (peer.version() != collab.version()) return;
        place(peer);
    }

    private void place(FsMessages.TextPeer peer) {
        buffer.setPeer(new PeerSelection(peer.writer(), peer.name(),
                Math.floorMod(peer.name().hashCode(), PeerSelection.COLORS), collab.toShown(peer.selections())));
    }

    /** Only while nothing is unconfirmed, so the offsets mean the same to the server. */
    private void sendCarets() {
        if (left || moved == null || !isSettled()) return;
        ask(FsMethods.TEXT_CARETS_MOVED,
                new FsMessages.TextCarets(path(), writer, epoch, collab.version(), moved));
        moved = null;
    }

    void receive(FsMessages.TextState state) {
        if (left || !joined || !state.epoch().equals(epoch)) return;
        if (state.from() > collab.version()) {
            rejoin();
            return;
        }
        apply(collab.receive(state.from(), state.updates()));
        serverDirty = state.dirty();
        document.setEtag(state.etag());
        send();
        moved();
    }

    private String path() {
        return document.resource().toString();
    }

    private <A, R> CgReply<R> ask(FsMethod<A, R> method, A args) {
        return workspace.calls().send(method, args);
    }

    private void join(String etag) {
        ask(FsMethods.TEXT_JOIN, new FsMessages.TextJoinRequest(path(), writer, epoch, collab.version(), etag))
                .onError(error -> {
                    // A replaced connection is joined again from rejoin; anything else and it is edited alone
                    if (!workspace.calls().replacing()) {
                        CrystalGuiCore.LOGGER.debug("[cgui-fs] {} is not shared: {}", path(), error);
                        leave();
                        moved();
                    }
                })
                .then(answer -> {
                    if (left || answer == null) return;
                    if (answer.snapshot()) snapshot(answer);
                    else apply(collab.receive(answer.from(), answer.updates()));
                    epoch = answer.epoch();
                    serverDirty = answer.dirty();
                    document.setEtag(answer.etag());
                    joined = true;
                    // Anything unanswered was lost with the old connection, or the updates above confirmed it
                    collab.refused();
                    send();
                    for (FsMessages.TextPeer peer : answer.peers()) place(peer);
                    moved();
                });
    }

    /** The whole text, where updates can't be had: what is unsent here is moved over the difference. */
    private void snapshot(FsMessages.TextJoinResponse answer) {
        Rope theirs = answer.same() ? collab.confirmed() : Rope.of(answer.content());
        ChangeSet difference = TextDiff.changes(collab.confirmed().toString(), theirs.toString());
        apply(collab.receive(collab.version(), List.of(new Update(SharedText.DISK, difference))));
        collab.restart(answer.version());
    }

    private void apply(ChangeSet foreign) {
        if (foreign.isEmpty()) return;
        applying = true;
        try {
            buffer.applyForeign(foreign);
        } finally {
            applying = false;
        }
    }

    private void send() {
        if (left || !joined) return;
        ChangeSet out = collab.send();
        if (out == null) return;
        long at = collab.version();
        ask(FsMethods.TEXT_PUSH, new FsMessages.TextPushRequest(path(), writer, epoch, at, out))
                .then(answer -> {
                    if (left || answer == null || answer.accepted()) return;
                    collab.refused();
                    // Refused without anything new to rebase over: wait, or this would spin
                    if (collab.version() > at) send();
                });
    }

    private void moved() {
        if (!left) document.refreshState();
        if (!left) onMoved.accept(this);
        if (!isSettled()) return;
        sendCarets();
        runWaiting();
    }

    private void runWaiting() {
        List<Runnable> waiting = new ArrayList<>(whenSettled);
        whenSettled.clear();
        for (Runnable task : waiting) task.run();
    }
}
