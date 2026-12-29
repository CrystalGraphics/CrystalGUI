package com.crystalgui.workbench.explorer;

import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.core.notify.Notification;
import com.crystalgui.core.notify.Notifications;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.ui.service.TransferFiles;
import com.crystalgui.workbench.ClipboardFiles;
import com.crystalgui.workbench.WorkbenchContext;

import javax.annotation.Nullable;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Project files out to the rest of the computer; {@code ProjectImport} brings them in.
 *
 * <p>The files are written to a temporary folder and that is what is copied: a project may be on a server, and a
 * client is never told where one is on disk. So a cut pasted elsewhere leaves the project as it was.</p>
 */
final class ExplorerFiles {

    /** The most one copy carries. */
    private static final long MOST_BYTES = 256L << 20;
    private static final int MOST_FILES = 10_000;

    private ExplorerFiles() {
    }

    // ── Out ──────────────────────────────────────────────────────────────────────────────────────

    static void export(WorkbenchContext workbench, ProjectFileTree tree, List<CgPath> paths, Consumer<Object> add) {
        new Export(workbench, tree, paths, add).next();
    }

    /** Reads what was copied, a request at a time, then writes it out on a worker. */
    private static final class Export {
        private final WorkbenchContext workbench;
        private final Consumer<Object> add;
        private final ArrayDeque<Pending> pending = new ArrayDeque<>();
        private final List<ClipboardFiles.Item> items = new ArrayList<>();
        private long bytes;

        private record Pending(CgPath source, String path, boolean folder) {
        }

        Export(WorkbenchContext workbench, ProjectFileTree tree, List<CgPath> paths, Consumer<Object> add) {
            this.workbench = workbench;
            this.add = add;
            for (CgPath path : paths) pending.add(new Pending(path, path.name(), tree.isDirectory(path)));
        }

        void next() {
            Pending next = pending.poll();
            if (next == null) {
                JobScheduler.shared()
                        .job(CgJobKey.of(ExplorerFiles.class, "export"), CgJobLane.LATENCY, context -> {
                            context.progress().begin("Copying files", items.size());
                            return ClipboardFiles.write(items, context);
                        })
                        .onDone(files -> {
                            if (!files.isEmpty()) add.accept(new TransferFiles(files, false));
                        })
                        .submit();
                return;
            }
            if (items.size() >= MOST_FILES) {
                tooMuch("Copied as paths only");
                return;
            }
            if (next.folder()) {
                items.add(new ClipboardFiles.Item(next.path(), null));
                workbench.workspace().follow(next.source().project()).then(copy -> {
                    for (FsMessages.TreeEntry entry : copy.children(next.source().path())) {
                        CgPath child = CgPath.of(next.source().project(), entry.path());
                        pending.add(new Pending(child, next.path() + "/" + child.name(), entry.directory()));
                    }
                    next();
                });
            } else {
                workbench.workspace().files().readWhole(Resource.of(next.source())).then(content -> {
                    bytes += content.bytes().length;
                    if (bytes > MOST_BYTES) {
                        tooMuch("Copied as paths only");
                        return;
                    }
                    items.add(new ClipboardFiles.Item(next.path(), content.bytes()));
                    next();
                });
            }
        }
    }

    private static void tooMuch(String result) {
        Notifications.show(Notification.info(result)
                .withDetail("More than " + (MOST_BYTES >> 20) + " MB or " + MOST_FILES + " files"));
    }
}
