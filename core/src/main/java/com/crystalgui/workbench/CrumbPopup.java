package com.crystalgui.workbench;

import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.core.collection.pick.QuickPickEntry;
import com.crystalgui.core.collection.pick.QuickPickItem;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.render.texture.asset.FileIconTheme;
import com.crystalgui.workbench.chrome.palette.QuickPick;

import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * What a breadcrumb opens: the folder's contents. A folder chosen lists that one, a file chosen opens.
 */
final class CrumbPopup {

    private record Child(Resource resource, boolean folder) {
    }

    private CrumbPopup() {
    }

    /** For the segment {@code up} steps above the file that is in front. */
    static void show(Workbench workbench, Resource file, int up) {
        CgPath path = file.asPath();
        if (path != null) {
            for (int i = 0; i < up && !path.isProjectRoot(); i++) path = path.parent();
            project(workbench, path);
        } else if (LocalFiles.SCHEME.equals(file.scheme())) {
            Path folder = LocalFiles.file(file);
            for (int i = 0; i < up && folder.getParent() != null; i++) folder = folder.getParent();
            disk(workbench, folder);
        }
    }

    private static void project(Workbench workbench, CgPath folder) {
        workbench.workspace().follow(folder.project()).then(copy -> {
            List<Child> children = new ArrayList<>();
            for (FsMessages.TreeEntry entry : copy.children(folder.path())) {
                children.add(new Child(Resource.of(CgPath.of(folder.project(), entry.path())), entry.directory()));
            }
            open(workbench, folder.isProjectRoot() ? folder.project() : folder.name(), children);
        });
    }

    private static void disk(Workbench workbench, Path folder) {
        JobScheduler.shared().job(CgJobKey.of(new Object(), "crumb-list"), CgJobLane.LATENCY, context -> {
            List<Child> children = new ArrayList<>();
            try (DirectoryStream<Path> listed = Files.newDirectoryStream(folder)) {
                for (Path child : listed) children.add(new Child(LocalFiles.resource(child), Files.isDirectory(child)));
            }
            return children;
        }).onDone(children -> {
            Path name = folder.getFileName();
            open(workbench, name == null ? folder.toString() : name.toString(), children);
        }).submit().onError(error -> CrystalGuiCore.LOGGER.warn("[cgui] could not list {}: {}", folder, error));
    }

    private static void open(Workbench workbench, String title, List<Child> children) {
        if (workbench.document() == null || children.isEmpty()) return;
        children.sort(Comparator.comparing((Child child) -> !child.folder())
                .thenComparing(child -> child.resource().name(), String.CASE_INSENSITIVE_ORDER));
        QuickPick pick = new QuickPick();
        pick.setTitle(title);
        pick.setPlaceholder("Name");
        pick.setSource((query, sink) -> {
            String typed = query.isEmpty() ? "" : query.text().toLowerCase(Locale.ROOT);
            for (int i = 0; i < children.size() && !sink.isCancelled(); i++) {
                Child child = children.get(i);
                String name = child.resource().name();
                if (!name.toLowerCase(Locale.ROOT).contains(typed)) continue;
                sink.accept(QuickPickEntry.plain(QuickPickItem.of(Integer.toString(i), name)
                        .withIconName(child.folder() ? FileIconTheme.getDefault().iconFor(name, true, false)
                                : FileIconTheme.getDefault().iconFor(name, workbench.workspace().diskPath(child.resource())))));
            }
        });
        pick.onAccepted.connect(id -> {
            Child chosen = children.get(Integer.parseInt(id));
            if (!chosen.folder()) {
                workbench.open(chosen.resource());
                return;
            }
            CgPath path = chosen.resource().asPath();
            if (path != null) project(workbench, path);
            else disk(workbench, LocalFiles.file(chosen.resource()));
        });
        pick.onClosed.connect(() -> pick.resultList().dispose());
        pick.removeWhenHidden();
        pick.open(workbench.document());
    }
}
