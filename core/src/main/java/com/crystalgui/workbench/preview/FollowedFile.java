package com.crystalgui.workbench.preview;

import com.crystalgui.document.Document;
import com.crystalgui.document.TextDocumentModel;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.client.ContentProvider;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.text.Rope;
import com.crystalgui.workbench.WorkbenchContext;

import java.nio.charset.StandardCharsets;

import javax.annotation.Nullable;

/**
 * Another file a preview reads, as it is now: what is typed where it is open, else what is saved.
 *
 * <pre>{@code
 * FollowedFile sheet = new FollowedFile(workbench, resource, () -> stale = true);
 * sheet.poll();                       // each frame
 * Object now = sheet.source();        // a Rope while open in an editor, else a String; null until it comes
 * sheet.close();
 * }</pre>
 *
 * <p>{@link #source()} answers the same object until the text changes, so comparing it by identity says whether to read
 * it again.</p>
 */
final class FollowedFile {

    private final WorkbenchContext workbench;
    private final Resource file;
    /** A project file's; null for an outside one, whose watcher is polled. */
    @Nullable
    private final WorkspaceClient.Watch watch;
    @Nullable
    private final ContentProvider.Watcher outside;
    @Nullable
    private String saved;
    private boolean fetching, missing;

    FollowedFile(WorkbenchContext workbench, Resource file) {
        this.workbench = workbench;
        this.file = file;
        ContentProvider provider = file.isProject() ? null : workbench.workspace().providerFor(file);
        outside = provider == null ? null : provider.watch(file);
        watch = file.isProject() ? workbench.workspace().watch(file, false) : null;
        if (watch != null) watch.onChanged.connect(changes -> fetch());
        fetch();
    }

    private void fetch() {
        fetching = true;
        workbench.workspace().read(file).then(found -> {
            fetching = false;
            missing = false;
            String now = new String(found.bytes(), StandardCharsets.UTF_8);
            if (!now.equals(saved)) saved = now;
        }).onError(gone -> {
            fetching = false;
            missing = true;
        });
    }

    void poll() {
        if (outside != null && outside.poll() != null) fetch();
    }

    @Nullable
    private Rope edited() {
        Document open = workbench.documents().get(file);
        return open != null && open.model() instanceof TextDocumentModel text ? text.buffer().document() : null;
    }

    @Nullable
    Object source() {
        Rope edited = edited();
        return edited != null ? edited : saved;
    }

    /** Whether its text is still on its way. */
    boolean isLoading() {
        return fetching && saved == null && edited() == null;
    }

    boolean isMissing() {
        return missing && edited() == null;
    }

    void close() {
        if (watch != null) watch.dispose();
        if (outside != null) outside.dispose();
    }
}
