package com.crystalgui.fs.server;

import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.project.ProjectInfo;
import com.crystalgui.fs.project.WorkspaceProject;
import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.fs.provider.CgFileEvent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * The projects clients have open: each is watched, and every subscriber is sent what changes in it. A project
 * nobody has open costs nothing but the memory of its last tree.
 *
 * <pre>{@code
 * ProjectManager projects = new ProjectManager(service, FileLane.background());
 * projects.onDelta((peer, delta) -> send(peer, delta)).onListChanged(peer -> sendList(peer));
 * FileTask<ProjectDelta> first = projects.subscribe(peer, "notes", "", 0);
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

    private static final class Open {
        final ProjectSnapshot snapshot;
        CgFileEvent.Source events = CgFileEvent.Source.NONE;
        /** The revision each subscriber was last sent. */
        final Map<Object, Long> subscribers = new LinkedHashMap<>();
        float sinceSweep;

        Open(ProjectSnapshot snapshot) {
            this.snapshot = snapshot;
        }
    }

    private final WorkspaceService files;
    private final FileLane lane;
    private final Map<String, Open> projects = new LinkedHashMap<>();
    private final Set<Object> listeners = new LinkedHashSet<>();
    private final AtomicBoolean refreshing = new AtomicBoolean();

    private BiConsumer<Object, FsMessages.ProjectDelta> onDelta = (peer, delta) -> { };
    private Consumer<Object> onListChanged = peer -> { };
    private List<ProjectInfo> listed = List.of();
    private float since;
    private float unrefreshed;

    public ProjectManager(WorkspaceService service, FileLane lane) {
        this.files = Objects.requireNonNull(service, "service").trusted();
        this.lane = Objects.requireNonNull(lane, "lane");
    }

    /** Where a change to an open project is sent; called on the server thread. */
    public ProjectManager onDelta(BiConsumer<Object, FsMessages.ProjectDelta> send) {
        this.onDelta = Objects.requireNonNull(send, "send");
        return this;
    }

    /** Hears, per listening peer, that the list of projects is not what it was; on the server thread. */
    public ProjectManager onListChanged(Consumer<Object> then) {
        this.onListChanged = Objects.requireNonNull(then, "then");
        return this;
    }

    /** {@code peer} has asked for the list, and is told when it changes. */
    public void listen(Object peer) {
        lane.run(() -> {
            if (listeners.isEmpty()) listed = files.projectInfos();
            listeners.add(peer);
        });
    }

    /**
     * The tree {@code peer} is missing, and every change from now. Permission is the caller's to check.
     *
     * @param epoch the epoch of the client's copy, or {@code ""} for none
     * @param since the revision of the client's copy
     */
    FileTask<FsMessages.ProjectDelta> subscribe(Object peer, WorkspaceProject project, String epoch, long since) {
        return FileTask.on(lane, () -> {
            Open open = projects.computeIfAbsent(project.id(),
                    id -> new Open(new ProjectSnapshot(files, project)));
            if (open.subscribers.isEmpty()) {
                open.events = files.watch(project.id());
                open.snapshot.sync("", "", false);
                open.sinceSweep = 0f;
            }
            FsMessages.ProjectDelta first = open.snapshot.delta(epoch, since);
            open.subscribers.put(peer, first.revision());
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
            for (Open open : projects.values()) release(open, peer);
        });
    }

    private void release(Open open, Object peer) {
        if (open.subscribers.remove(peer) != null && open.subscribers.isEmpty()) {
            open.events.close();
            open.events = CgFileEvent.Source.NONE;
        }
    }

    /** A change made through the workspace, so it is sent with who made it and without waiting for a watcher. */
    public void touched(CgPath path, String author) {
        lane.run(() -> {
            Open open = projects.get(path.project());
            if (open != null && !open.subscribers.isEmpty()) open.snapshot.sync(path.path(), author, true);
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
        refreshList();
        for (Map.Entry<String, Open> each : projects.entrySet()) {
            Open open = each.getValue();
            if (open.subscribers.isEmpty()) continue;
            readChanges(open, elapsed);
            long revision = open.snapshot.revision();
            for (Map.Entry<Object, Long> subscriber : open.subscribers.entrySet()) {
                if (subscriber.getValue() >= revision) continue;
                FsMessages.ProjectDelta delta = open.snapshot.delta(open.snapshot.epoch(), subscriber.getValue());
                subscriber.setValue(revision);
                Object peer = subscriber.getKey();
                lane.onServer(() -> onDelta.accept(peer, delta));
            }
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
            return;
        }
        for (String path : paths) open.snapshot.sync(path, "", false);
    }

    private void refreshList() {
        if (listeners.isEmpty()) return;
        List<ProjectInfo> now = files.projectInfos();
        if (now.equals(listed)) return;
        listed = now;
        for (Object peer : new ArrayList<>(listeners)) lane.onServer(() -> onListChanged.accept(peer));
    }

    public void close() {
        lane.run(() -> {
            for (Open open : projects.values()) open.events.close();
            projects.clear();
            listeners.clear();
        });
        lane.finish();
    }
}
