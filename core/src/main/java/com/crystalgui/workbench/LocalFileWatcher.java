package com.crystalgui.workbench;

import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.client.ContentProvider;
import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.fs.provider.CgFileEvent;
import com.crystalgui.fs.provider.NioFileEventSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;

import org.jetbrains.annotations.Nullable;

/**
 * What something else does to one file on this computer. The folder's watch says when to look; a slow look of its own
 * covers what a watch misses (network drives, a renamed parent, a platform that polls). Hashing is off the frame thread.
 */
final class LocalFileWatcher implements ContentProvider.Watcher {

    private static final long LOOK_EVERY = 2000;
    /** A save that replaces the file has it missing for a moment. */
    private static final long GONE_AFTER = 500;

    private final Resource resource;
    private final Path file;
    private final CgFileEvent.Source folder;

    @Nullable
    private volatile FsMessages.FileChange found;
    private volatile boolean looking;
    private volatile long lookAt;

    // Only the one look running touches these
    private long modified = -1, size = -1, missingSince;
    private boolean reportedGone;

    LocalFileWatcher(Resource resource, Path file) {
        this.resource = resource;
        this.file = file;
        Path parent = file.getParent();
        this.folder = parent == null ? CgFileEvent.Source.NONE : NioFileEventSource.openFlat(LocalFiles.SCHEME, parent);
    }

    @Override
    @Nullable
    public FsMessages.FileChange poll() {
        boolean stirred = !folder.drain().isEmpty();
        long now = System.currentTimeMillis();
        if (stirred) lookAt = now;
        if (!looking && now >= lookAt) {
            looking = true;
            lookAt = now + LOOK_EVERY;
            JobScheduler.shared().job(CgJobKey.of(this, "local-look"), CgJobLane.BACKGROUND, context -> {
                try {
                    look();
                } finally {
                    looking = false;
                }
                return null;
            }).submit();
        }
        FsMessages.FileChange change = found;
        if (change != null) found = null;
        return change;
    }

    private void look() throws IOException {
        try {
            BasicFileAttributes attributes = Files.readAttributes(file, BasicFileAttributes.class);
            long at = attributes.lastModifiedTime().toMillis();
            boolean back = missingSince != 0;
            missingSince = 0;
            reportedGone = false;
            if (!back && at == modified && attributes.size() == size) return;
            String version = attributes.size() > LocalFiles.MOST_BYTES ? LocalFiles.stamp(attributes)
                    : LocalFiles.versionOf(Files.readAllBytes(file));
            modified = at;
            size = attributes.size();
            found = new FsMessages.FileChange(resource.toString(), FsMessages.ChangeKind.MODIFIED, version);
        } catch (NoSuchFileException gone) {
            long now = System.currentTimeMillis();
            if (missingSince == 0) missingSince = now;
            if (!reportedGone && now - missingSince >= GONE_AFTER) {
                reportedGone = true;
                found = new FsMessages.FileChange(resource.toString(), FsMessages.ChangeKind.DELETED, "");
            }
            if (!reportedGone) lookAt = now + GONE_AFTER;
        }
    }

    @Override
    public void dispose() {
        folder.close();
    }
}
