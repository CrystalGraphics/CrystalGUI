package com.crystalgui.fs.client;

import com.crystalgui.core.signal.Signal;
import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgraphics.job.reply.CgReply;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Somewhere projects live: a server's workspace is one, and {@link WorkspaceClient} is how it is reached.
 *
 * <pre>{@code
 * ProjectCatalog catalog = new ProjectCatalog();
 * catalog.add(workspace);          // a WorkspaceClient is a ProjectSource
 * }</pre>
 */
public interface ProjectSource {

    /** Stable for as long as the source is, and unique among the sources of one catalog. */
    String sourceId();

    CgReply<List<FsMessages.ProjectEntry>> projects();

    /**
     * The one handle on a project of this source, which may be asked for before the source has listed it:
     * a window restored by id has no need to wait.
     */
    Project project(String id);

    /** Where the files of these projects are read and written. */
    WorkspaceClient workspace();

    /** The list {@link #projects} answers has changed. */
    Signal.Action onDidChangeProjects();

    /** A project's tree, kept current from now on. */
    CgReply<ProjectCopy> follow(String project);

    /** The copy of a followed project, or null. */
    @Nullable
    ProjectCopy copy(String project);
}
