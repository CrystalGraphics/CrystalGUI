package com.crystalgui.fs.client;

import com.crystalgui.fs.project.ProjectInfo;
import com.crystalgraphics.job.reply.CgReply;
import org.jetbrains.annotations.Nullable;

/**
 * One project of one source, and the only object for it: {@link ProjectSource#project} and
 * {@link ProjectCatalog} answer the same one, so it is what to hold on to.
 *
 * <pre>{@code
 * project.open().then(copy -> show(copy.children("")));
 * }</pre>
 *
 * <p>Its id is unique only within its {@link #source()}.</p>
 */
public final class Project {

    private final ProjectSource source;
    private ProjectInfo info;

    Project(ProjectSource source, ProjectInfo info) {
        this.source = source;
        this.info = info;
    }

    public ProjectSource source() {
        return source;
    }

    /** Reads and writes this project's files. */
    public WorkspaceClient workspace() {
        return source.workspace();
    }

    public String id() {
        return info.id();
    }

    /** As last heard: a rename changes the name and keeps this object. */
    public ProjectInfo info() {
        return info;
    }

    void heard(ProjectInfo now) {
        info = now;
    }

    /** The project's tree, kept current from the first call. */
    public CgReply<ProjectCopy> open() {
        return source.follow(id());
    }

    /** The tree, or null before {@link #open} has answered. */
    @Nullable
    public ProjectCopy copy() {
        return source.copy(id());
    }

    @Override
    public String toString() {
        return source.sourceId() + "/" + id();
    }
}
