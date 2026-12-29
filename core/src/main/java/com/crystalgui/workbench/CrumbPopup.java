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
import com.crystalgui.text.lang.SymbolInfo;
import com.crystalgui.ui.box.Box;
import com.crystalgui.widget.display.SymbolIcon;
import com.crystalgui.workbench.chrome.palette.QuickPick;
import com.crystalgui.workbench.chrome.status.Breadcrumbs;

import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;

/**
 * What a breadcrumb opens: the folder's contents. A folder chosen lists that one, a file chosen opens.
 */
final class CrumbPopup {

    private record Child(Resource resource, boolean folder) {
    }

    /** The header's own left and right padding. */
    private static final float HEADER_PADDING = 24f;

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
            open(workbench, workbench.saveActions.folderTrail(folder), up -> {
                CgPath at = folder;
                for (int i = 0; i < up && !at.isProjectRoot(); i++) at = at.parent();
                project(workbench, at);
            }, children);
        });
    }

    private static void disk(Workbench workbench, Path folder) {
        JobScheduler.shared().job(CgJobKey.of(new Object(), "crumb-list"), CgJobLane.LATENCY, context -> {
            List<Child> children = new ArrayList<>();
            try (DirectoryStream<Path> listed = Files.newDirectoryStream(folder)) {
                for (Path child : listed) children.add(new Child(LocalFiles.resource(child), Files.isDirectory(child)));
            }
            return children;
        }).onDone(children -> open(workbench, workbench.saveActions.diskTrail(folder, true), up -> {
            Path at = folder;
            for (int i = 0; i < up && at.getParent() != null; i++) at = at.getParent();
            disk(workbench, at);
        }, children)).submit().onError(error -> CrystalGuiCore.LOGGER.warn("[cgui] could not list {}: {}", folder, error));
    }

    /** {@code trail} leads to the listed folder; {@code above} lists the one that many levels over it. */
    private static void open(Workbench workbench, List<Breadcrumbs.Crumb> trail, IntConsumer above,
                             List<Child> children) {
        if (workbench.document() == null || children.isEmpty()) return;
        children.sort(Comparator.comparing((Child child) -> !child.folder())
                .thenComparing(child -> child.resource().name(), String.CASE_INSENSITIVE_ORDER));
        QuickPick pick = new QuickPick();
        Breadcrumbs heading = new Breadcrumbs().setCrumbs(trail);
        int shown = Math.min(trail.size(), Breadcrumbs.MAX_SEGMENTS);
        heading.onSegmentChosen.connect(segment -> {
            pick.hide();
            above.accept(shown - 1 - segment);
        });
        pick.setHeading(heading);
        pick.setPlaceholder("Name");
        pick.setSource((query, sink) -> {
            String typed = query.isEmpty() ? "" : query.text().toLowerCase(Locale.ROOT);
            for (int i = 0; i < children.size() && !sink.isCancelled(); i++) {
                Child child = children.get(i);
                String name = child.resource().name();
                if (!name.toLowerCase(Locale.ROOT).contains(typed)) continue;
                sink.accept(QuickPickEntry.plain(row(workbench, Integer.toString(i), child)));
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
        FileRowMenu.attach(pick, workbench, id -> children.get(Integer.parseInt(id)).resource());
        pick.removeWhenHidden();
        pick.open(workbench.document());
        workbench.document().scheduler().afterLayout(heading, seconds -> {
            Box bar = pick.headerBar().box();
            if (bar != null) heading.fit(bar.width() - HEADER_PADDING);
        });
    }

    /** A row drawn as the file tree would: a folder by its job in the project, a file by what it declares. */
    private static QuickPickItem row(Workbench workbench, String id, Child child) {
        Resource resource = child.resource();
        String name = resource.name();
        FileIconTheme theme = FileIconTheme.getDefault();
        QuickPickItem item = QuickPickItem.of(id, name);
        if (child.folder()) {
            CgPath path = resource.asPath();
            item = item.withIconName(theme.iconFor(name, true, false));
            return path == null ? item : item.withIconClass(SymbolIcon.classFor(workbench.projectListing().roleOf(path)));
        }
        SymbolInfo declared = workbench.workspace().symbolOf(resource);
        return declared != null && declared.kind() != null
                ? item.withKind(declared.kind(), declared.modifiers())
                : item.withIconName(theme.iconFor(name, () -> workbench.workspace().diskPath(resource)));
    }
}
