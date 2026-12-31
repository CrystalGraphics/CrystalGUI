package com.crystalgui.fs.server;

import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.project.ProjectInfo;
import com.crystalgui.fs.project.WorkspaceProject;
import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.fs.provider.CgFileEvent;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

import javax.annotation.Nullable;

/**
 * The projects clients have open: each is watched, and every subscriber is sent what changes in it. A project
 * nobody has open costs nothing but the memory of its last tree.
 *
 * <pre>{@code
 * ProjectManager projects = new ProjectManager(service, FileLane.background());
 * projects.listen(peer, () -> sendList(peer));
 * FileTask<ProjectDelta> first = projects.subscribe(peer, project, "", 0, delta -> send(peer, delta));
 * projects.update(seconds);   // every server tick
 * }</pre>
 *
 * <p>Everything about a subscription happens on the lane given, in the order asked, so a subscriber's first tree
 * is sent before any change to it.</p>
 */
public final class ProjectManager {

    private static final float REFRESH_SECONDS = 0.25f;
    /** A watched project is still read now and then: a watcher can miss a change. */
    private static final float SWEEP_SECONDS = 30f;
    private static final float UNWATCHED_SWEEP_SECONDS = 2f;
    /** How long a refresh spends on hashes a first read left out; other file work waits behind it. */
    private static final long HASHING_PER_REFRESH = 100_000_000L;

    private static final class Open {
        final ProjectSnapshot snapshot;
        CgFileEvent.Source events = CgFileEvent.Source.NONE;
        final Map<Object, Follower> subscribers = new LinkedHashMap<>();
        float sinceSweep;

        Open(ProjectSnapshot snapshot) {
            this.snapshot = snapshot;
        }
    }

    private static final class Follower {
        /** The revision last sent. */
        long sent;
        final Consumer<FsMessages.ProjectDelta> push;

        Follower(long sent, Consumer<FsMessages.ProjectDelta> push) {
            this.sent = sent;
            this.push = push;
        }
    }

    private final WorkspaceService files;
    private final FileLane lane;
    private final SharedTexts texts;
    private final Map<String, Open> projects = new LinkedHashMap<>();
    private final Map<Object, Runnable> listeners = new LinkedHashMap<>();
    private final AtomicBoolean refreshing = new AtomicBoolean();

    private List<ProjectInfo> listed = List.of();
    private float since;
    private float unrefreshed;
    @Nullable
    private Path hashFolder;

    public ProjectManager(WorkspaceService service, FileLane lane) {
        this.files = Objects.requireNonNull(service, "service").trusted();
        this.lane = Objects.requireNonNull(lane, "lane");
        this.texts = new SharedTexts(files, lane);
    }

    /** Where unsaved edits to shared texts are written, so a restart keeps them. Unset, they live in memory. */
    public ProjectManager keepUnsavedIn(Path folder) {
        lane.run(() -> texts.keepIn(folder));
        return this;
    }

    /** Where files' hashes are kept between runs, so unchanged ones are not read again. Unset, they are read. */
    public ProjectManager keepHashesIn(Path folder) {
        lane.run(() -> hashFolder = folder);
        return this;
    }

    /** The texts being edited. The file thread's. */
    SharedTexts texts() {
        return texts;
    }

    /** {@code peer} has asked for the list; {@code changed} runs on the server thread when it is not that list. */
    public void listen(Object peer, Runnable changed) {
        lane.run(() -> {
            if (listeners.isEmpty()) listed = files.projectInfos();
            listeners.put(peer, changed);
        });
    }

    /**
     * The tree {@code peer} is missing, and every change from now. Permission is the caller's to check.
     *
     * @param epoch the epoch of the client's copy, or {@code ""} for none
     * @param since the revision of the client's copy
     * @param push  takes each later change, on the server thread
     */
    FileTask<FsMessages.ProjectDelta> subscribe(Object peer, WorkspaceProject project, String epoch, long since,
                                                Consumer<FsMessages.ProjectDelta> push) {
        return FileTask.on(lane, () -> {
            Open open = projects.computeIfAbsent(project.id(),
                    id -> new Open(new ProjectSnapshot(files, project,
                            hashFolder == null ? HashCache.none() : HashCache.at(hashFolder.resolve(id)))));
            if (open.subscribers.isEmpty()) {
                open.events = files.watch(project.id());
                open.snapshot.sync("", "", false);
                keepIfWhole(open);
                open.sinceSweep = 0f;
            }
            FsMessages.ProjectDelta first = open.snapshot.delta(epoch, since);
            open.subscribers.put(peer, new Follower(first.revision(), push));
            return first;
        });
    }

    public void unsubscribe(Object peer, String project) {
        lane.run(() -> {
            Open open = projects.get(project);
            if (open != null) release(open, peer);
        });
    }

    public void forget(Object peer) {
        lane.run(() -> {
            listeners.remove(peer);
            texts.forget(peer);
            for (Open open : projects.values()) release(open, peer);
        });
    }

    private void release(Open open, Object peer) {
        if (open.subscribers.remove(peer) != null && open.subscribers.isEmpty()) {
            open.events.close();
            open.events = CgFileEvent.Source.NONE;
            open.snapshot.keep();
        }
    }

    /** A change made through the workspace, so it is sent with who made it and without waiting for a watcher. */
    public void touched(CgPath path, String author) {
        lane.run(() -> {
            texts.diskChanged(path);
            relistForIcon(path.path());
            Open open = projects.get(path.project());
            if (open == null || open.subscribers.isEmpty()) return;
            open.snapshot.sync(path.path(), author, true);
            send(open);
        });
    }

    public void update(float deltaSeconds) {
        lane.deliver();
        since += deltaSeconds;
        unrefreshed += deltaSeconds;
        if (since < REFRESH_SECONDS || !refreshing.compareAndSet(false, true)) return;
        float elapsed = unrefreshed;
        since = 0f;
        unrefreshed = 0f;
        lane.run(() -> {
            try {
                refresh(elapsed);
            } finally {
                refreshing.set(false);
            }
        });
        lane.deliver();
    }

    private void refresh(float elapsed) {
        texts.update(elapsed);
        refreshList();
        for (Map.Entry<String, Open> each : projects.entrySet()) {
            Open open = each.getValue();
            if (open.subscribers.isEmpty()) continue;
            readChanges(open, elapsed);
            if (open.snapshot.hasUnhashed()) open.snapshot.hashSome(HASHING_PER_REFRESH);
            send(open);
        }
    }

    /** Writes a fully hashed project's hashes now: a server that is killed closes nothing. */
    private void keepIfWhole(Open open) {
        if (!open.snapshot.hasUnhashed()) open.snapshot.keep();
    }

    /** Sends each subscriber what it has not had. */
    private void send(Open open) {
        long revision = open.snapshot.revision();
        for (Follower follower : open.subscribers.values()) {
            if (follower.sent >= revision) continue;
            FsMessages.ProjectDelta delta = open.snapshot.delta(open.snapshot.epoch(), follower.sent);
            follower.sent = revision;
            lane.onServer(() -> follower.push.accept(delta));
        }
    }

    private void readChanges(Open open, float elapsed) {
        Set<String> paths = new LinkedHashSet<>();
        boolean everything = false;
        for (CgFileEvent event : open.events.drain()) {
            if (event.isOverflow()) everything = true;
            else paths.add(event.path().path());
        }
        open.sinceSweep += elapsed;
        float every = open.events == CgFileEvent.Source.NONE ? UNWATCHED_SWEEP_SECONDS : SWEEP_SECONDS;
        if (everything || open.sinceSweep >= every) {
            open.sinceSweep = 0f;
            open.snapshot.sync("", "", false);
            keepIfWhole(open);
            texts.diskChanged(CgPath.ofProject(open.snapshot.projectId()));
            return;
        }
        for (String path : paths) {
            relistForIcon(path);
            open.snapshot.sync(path, "", false);
            texts.diskChanged(CgPath.of(open.snapshot.projectId(), path));
        }
    }

    /** An icon is read as projects are listed, so a saved one is a changed list. */
    private void relistForIcon(String path) {
        if (!path.startsWith(ProjectIcons.FOLDER + "/icon")) return;
        listed = null;
        refreshList();
    }

    private void refreshList() {
        if (listeners.isEmpty()) return;
        List<ProjectInfo> now = files.projectInfos();
        if (now.equals(listed)) return;
        listed = now;
        for (Runnable changed : new ArrayList<>(listeners.values())) lane.onServer(changed);
    }

    public void close() {
        lane.run(() -> {
            texts.close();
            for (Open open : projects.values()) {
                open.events.close();
                open.snapshot.keep();
            }
            projects.clear();
            listeners.clear();
        });
        lane.finish();
    }
}
