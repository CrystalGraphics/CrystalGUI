package com.crystalgui.fs.server;

import com.crystalgui.text.SelectionModel;
import com.crystalgui.text.Selection;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.fs.CgFileError;
import com.crystalgui.fs.CgFileSystemException;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.ContentHash;
import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.text.ChangeSet;
import com.crystalgui.text.LineEnding;
import com.crystalgui.text.Rope;
import com.crystalgui.text.TextEncoding;
import com.crystalgui.text.collab.SharedText;
import com.crystalgui.text.collab.Update;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import javax.annotation.Nullable;

/**
 * The server's copies of the text files being edited: one per file however many edit it, kept while anybody has it
 * or it holds unsaved edits. Unsaved edits are written to {@link #keepIn}'s folder, so a restart keeps them.
 *
 * <p>Every method runs on the file thread. Pushes go out through {@link FileLane#onServer}, ahead of the answer to
 * the request that caused them.</p>
 */
final class SharedTexts {

    /** Larger files aren't shared: their text would not fit in one message. */
    static final long MAX_BYTES = 4L * 1024 * 1024;

    private static final float STORE_SECONDS = 1f;

    private static final class Member {
        final Set<String> writers = new LinkedHashSet<>();
        Consumer<FsMessages.TextState> push;
        Consumer<FsMessages.TextPeer> carets;
    }

    private record Carets(String name, List<Selection> selections) {
    }

    private static final class Held {
        CgPath path;
        final SharedText text;
        final LineEnding ending;
        final TextEncoding encoding;
        final String epoch = UUID.randomUUID().toString();
        /** The file's version as last read or written. */
        String etag;
        final Map<Object, Member> members = new LinkedHashMap<>();
        /** By writer, at the current version. */
        final Map<String, Carets> carets = new LinkedHashMap<>();
        /** Changed since it was last written to the unsaved folder. */
        boolean unstored;

        Held(CgPath path, SharedText text, LineEnding ending, TextEncoding encoding, String etag) {
            this.path = path;
            this.text = text;
            this.ending = ending;
            this.encoding = encoding;
            this.etag = etag;
        }

        byte[] bytes(Rope content) {
            return encoding.encode(ending.applyTo(content.toString()));
        }
    }

    private record Unsaved(String saved, String content) {
    }

    private final WorkspaceService files;
    private final FileLane lane;
    private final Map<CgPath, Held> texts = new LinkedHashMap<>();
    @Nullable
    private Path unsaved;
    private float sinceStore;

    SharedTexts(WorkspaceService files, FileLane lane) {
        this.files = files;
        this.lane = lane;
    }

    void keepIn(Path folder) {
        this.unsaved = folder;
    }

    FsMessages.TextJoinResponse join(Object peer, CgPath path, FsMessages.TextJoinRequest request,
                                     Consumer<FsMessages.TextState> push, Consumer<FsMessages.TextPeer> carets) {
        Held held = texts.get(path);
        // Nobody was watching the file for a text nobody had
        if (held != null && held.members.isEmpty()) refresh(held);
        held = held(path);
        Member member = held.members.computeIfAbsent(peer, joined -> new Member());
        member.writers.add(request.writer());
        member.push = push;
        member.carets = carets;
        SharedText text = held.text;
        if (request.epoch().equals(held.epoch)) {
            List<Update> missing = text.since(request.version());
            if (missing != null) {
                return new FsMessages.TextJoinResponse(held.epoch, text.version(), false, false, "",
                        request.version(), missing, text.isDirty(), held.etag, peers(held, request.writer()));
            }
        }
        boolean same = !text.isDirty() && request.etag().equals(held.etag);
        return new FsMessages.TextJoinResponse(held.epoch, text.version(), true, same,
                same ? "" : text.content().toString(), text.version(), List.of(), text.isDirty(), held.etag,
                peers(held, request.writer()));
    }

    private static List<FsMessages.TextPeer> peers(Held held, String but) {
        List<FsMessages.TextPeer> peers = new ArrayList<>();
        held.carets.forEach((writer, at) -> {
            if (!writer.equals(but)) peers.add(peer(held, writer, at));
        });
        return peers;
    }

    private static FsMessages.TextPeer peer(Held held, String writer, Carets at) {
        return new FsMessages.TextPeer(held.epoch, writer, at.name(), held.text.version(), at.selections());
    }

    /** Where {@code writer}'s carets are, told to everyone else. */
    void carets(CgPath path, String name, FsMessages.TextCarets moved) {
        Held held = texts.get(path);
        if (held == null || !held.epoch.equals(moved.epoch())) return;
        List<Update> since = held.text.since(moved.version());
        if (since == null) return;
        List<Selection> at = moved.selections();
        for (Update update : since) at = SelectionModel.mapThrough(at, update.changes());
        Carets carets = new Carets(name, at);
        held.carets.put(moved.writer(), carets);
        tell(held, peer(held, moved.writer(), carets));
    }

    private void tell(Held held, FsMessages.TextPeer peer) {
        for (Member member : held.members.values()) {
            Consumer<FsMessages.TextPeer> push = member.carets;
            lane.onServer(() -> push.accept(peer));
        }
    }

    private void gone(Held held, String writer) {
        if (held.carets.remove(writer) != null) {
            tell(held, new FsMessages.TextPeer(held.epoch, writer, "", held.text.version(), List.of()));
        }
    }

    /** False when {@code changes} weren't made on the current text: the writer takes the updates and tries again. */
    boolean push(CgPath path, String writer, String epoch, long version, ChangeSet changes) {
        Held held = texts.get(path);
        if (held == null || !held.epoch.equals(epoch) || !held.text.push(version, changes, writer)) return false;
        held.unstored = true;
        send(held, version, List.of(new Update(writer, changes)));
        return true;
    }

    /** Writes the text to its file and answers the file's new version. */
    String save(WorkspaceActor actor, CgPath path) {
        Held held = texts.get(path);
        if (held == null) throw new CgFileSystemException(CgFileError.FILE_NOT_FOUND, path + " is not being edited");
        String written;
        try {
            written = files.write(actor, path, held.bytes(held.text.content()), held.etag);
        } catch (WorkspaceConflictException outside) {
            // Somebody else wrote the file: their change joins the text, and both are saved
            diskChanged(path);
            written = files.write(actor, path, held.bytes(held.text.content()), held.etag);
        }
        held.text.saved();
        held.etag = written;
        held.unstored = true;
        send(held, held.text.version(), List.of());
        return written;
    }

    void leave(Object peer, CgPath path, String writer, boolean discard) {
        Held held = texts.get(path);
        if (held == null) return;
        Member member = held.members.get(peer);
        if (member != null) {
            member.writers.remove(writer);
            if (member.writers.isEmpty()) held.members.remove(peer);
        }
        gone(held, writer);
        if (discard && held.members.isEmpty()) {
            held.text.revert();
            held.unstored = true;
        }
        drop(held);
    }

    void forget(Object peer) {
        for (Held held : new ArrayList<>(texts.values())) {
            Member member = held.members.remove(peer);
            if (member == null) continue;
            for (String writer : member.writers) gone(held, writer);
            drop(held);
        }
    }

    /**
     * The file or folder at {@code path} may have changed: each text there takes the difference as another writer's
     * edit.
     */
    void diskChanged(CgPath path) {
        for (Held held : under(path)) refresh(held);
    }

    private List<Held> under(CgPath path) {
        String at = path.path();
        List<Held> found = new ArrayList<>();
        for (Held held : texts.values()) {
            String each = held.path.path();
            if (held.path.project().equals(path.project())
                    && (at.isEmpty() || each.equals(at) || each.startsWith(at + "/"))) {
                found.add(held);
            }
        }
        return found;
    }

    private void refresh(Held held) {
        WorkspaceService.FileContent disk;
        try {
            disk = files.read(WorkspaceActor.LOCAL, held.path);
        } catch (CgFileSystemException gone) {
            // Deleted: the writers hear it from the project's changes, and a save writes it again
            texts.remove(held.path);
            erase(held.path);
            return;
        }
        if (disk.etag().equals(held.etag)) return;
        long before = held.text.version();
        Update update = held.text.diskChanged(rope(disk.content()));
        held.etag = disk.etag();
        held.unstored = true;
        send(held, before, update == null ? List.of() : List.of(update));
    }

    /** A file or folder was renamed through the workspace: its texts go with it. */
    void moved(CgPath from, CgPath to) {
        for (Held held : under(from)) {
            String rest = held.path.path().substring(from.path().length());
            texts.remove(held.path);
            erase(held.path);
            held.path = CgPath.of(to.project(), from.path().isEmpty() ? rest : to.path() + rest);
            held.unstored = true;
            texts.put(held.path, held);
            store(held);
        }
    }

    void update(float elapsed) {
        sinceStore += elapsed;
        if (sinceStore < STORE_SECONDS) return;
        sinceStore = 0f;
        store();
    }

    void close() {
        store();
        texts.clear();
    }

    private Held held(CgPath path) {
        Held held = texts.get(path);
        if (held != null) return held;
        if (files.stat(WorkspaceActor.LOCAL, path).size() > MAX_BYTES) {
            throw new CgFileSystemException(CgFileError.FILE_TOO_LARGE, path + " is too large to edit together");
        }
        WorkspaceService.FileContent disk = files.read(WorkspaceActor.LOCAL, path);
        TextEncoding encoding = TextEncoding.sniff(disk.content());
        LineEnding ending = LineEnding.detect(encoding.decode(disk.content()));
        Rope onDisk = rope(disk.content());

        Unsaved kept = read(path);
        SharedText text = kept == null ? new SharedText(onDisk)
                : new SharedText(Rope.of(kept.saved()), Rope.of(kept.content()));
        // The file may have changed while the server was down
        if (kept != null) text.diskChanged(onDisk);
        held = new Held(path, text, ending, encoding, disk.etag());
        texts.put(path, held);
        return held;
    }

    private static Rope rope(byte[] bytes) {
        return Rope.of(LineEnding.normalise(TextEncoding.sniff(bytes).decode(bytes)));
    }

    private void send(Held held, long from, List<Update> updates) {
        for (Update update : updates) {
            held.carets.replaceAll((writer, at) -> new Carets(at.name(),
                    SelectionModel.mapThrough(at.selections(), update.changes())));
        }
        FsMessages.TextState state = new FsMessages.TextState(held.path.toString(), held.epoch, from, updates,
                held.text.isDirty(), held.etag);
        for (Member member : held.members.values()) {
            Consumer<FsMessages.TextState> push = member.push;
            lane.onServer(() -> push.accept(state));
        }
    }

    private void drop(Held held) {
        if (!held.members.isEmpty()) return;
        store(held);
        if (!held.text.isDirty()) texts.remove(held.path);
    }

    // ── Unsaved edits on disk ───────────────────────────────────────────────────────────────────

    private void store() {
        for (Held held : texts.values()) store(held);
    }

    private void store(Held held) {
        if (!held.unstored || unsaved == null) return;
        held.unstored = false;
        if (!held.text.isDirty()) {
            erase(held.path);
            return;
        }
        try {
            Files.createDirectories(unsaved);
            Path part = unsaved.resolve(name(held.path) + ".part");
            try (DataOutputStream out = new DataOutputStream(Files.newOutputStream(part))) {
                put(out, held.text.savedContent());
                put(out, held.text.content());
            }
            Files.move(part, unsaved.resolve(name(held.path)), StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException failed) {
            held.unstored = true;
            CrystalGuiCore.LOGGER.warn("[cgui-fs] could not keep the unsaved edits to {}", held.path, failed);
        }
    }

    @Nullable
    private Unsaved read(CgPath path) {
        if (unsaved == null) return null;
        Path file = unsaved.resolve(name(path));
        if (!Files.isRegularFile(file)) return null;
        try (DataInputStream in = new DataInputStream(Files.newInputStream(file))) {
            return new Unsaved(take(in), take(in));
        } catch (IOException | RuntimeException unreadable) {
            CrystalGuiCore.LOGGER.warn("[cgui-fs] could not read the unsaved edits to {}", path, unreadable);
            return null;
        }
    }

    private void erase(CgPath path) {
        if (unsaved == null) return;
        try {
            Files.deleteIfExists(unsaved.resolve(name(path)));
        } catch (IOException failed) {
            CrystalGuiCore.LOGGER.warn("[cgui-fs] could not drop the unsaved edits to {}", path, failed);
        }
    }

    private static void put(DataOutputStream out, Rope text) throws IOException {
        byte[] bytes = text.toString().getBytes(StandardCharsets.UTF_8);
        out.writeInt(bytes.length);
        out.write(bytes);
    }

    private static String take(DataInputStream in) throws IOException {
        byte[] bytes = new byte[in.readInt()];
        in.readFully(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static String name(CgPath path) {
        return ContentHash.of(path.toString().getBytes(StandardCharsets.UTF_8)) + ".json";
    }
}
