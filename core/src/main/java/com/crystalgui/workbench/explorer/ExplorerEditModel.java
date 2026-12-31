package com.crystalgui.workbench.explorer;

import com.crystalgui.render.texture.asset.SystemIcons;
import com.crystalgui.ui.dom.UIElement;
import java.nio.file.Path;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.render.texture.asset.FileIconTheme;
import com.crystalgui.widget.display.SymbolIcon;
import com.crystalgui.widget.display.UIImage;
import com.crystalgui.text.lang.SymbolInfo;
import com.crystalgraphics.media.image.codec.CgImageTypes;
import com.crystalgui.ui.input.keymap.KeyStroke;
import com.crystalgui.core.undo.UndoCommands;
import com.crystalgui.widget.overlay.Confirmation;
import com.crystalgui.ui.service.TransferData;
import com.crystalgui.workbench.LinkedFiles;
import com.crystalgui.ui.service.LinkedPicture;
import com.crystalgui.ui.service.TransferFiles;
import com.crystalgui.ui.service.TransferPicture;
import com.crystalgui.workbench.ProjectImport;
import com.crystalgui.ui.service.UiClipboard;
import java.util.function.Consumer;
import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.crystalgraphics.job.reply.CgReply;
import com.crystalgui.core.notify.Notification;
import com.crystalgui.core.notify.Notifications;
import com.crystalgui.document.Document;
import com.crystalgui.document.DraggedResources;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.client.FileOperations;
import com.crystalgui.widget.collection.tree.TreeEditModel;
import com.crystalgui.workbench.WorkbenchContext;
import com.crystalgui.workbench.WorkbenchSettings;

/**
 * What dragging, pasting, deleting and renaming do to <b>files</b> — the Project panel's half of
 * {@code TreeEditing}.
 *
 * <p>Unordered: the listing sorts, so a drop lands in a folder and a file means its folder. Every verb goes
 * through the workspace's file service as one undo step, and a failure is named per file.</p>
 */
final class ExplorerEditModel implements TreeEditModel<CgPath> {

    private final WorkbenchContext workbench;

    private final ProjectFileTree tree;

    ExplorerEditModel(WorkbenchContext workbench, ProjectFileTree tree) {
        this.workbench = workbench;
        this.tree = tree;
    }

    @Override
    public boolean isOrdered() {
        return false;
    }

    @Nullable
    @Override
    public CgPath parentOf(CgPath path) {
        return path.isProjectRoot() ? null : path.parent();
    }

    @Override
    public int indexOf(CgPath path) {
        return -1;
    }

    @Override
    public boolean isContainer(CgPath path) {
        return tree.isDirectory(path);
    }

    /** Anything but a project root, a row still being named, or a path the server will refuse. */
    @Override
    public boolean canEdit(CgPath path) {
        return !path.isProjectRoot() && !WorkspaceTreeSource.isPlaceholder(path) && mayWrite(path);
    }

    @Override
    public boolean canDrop(List<CgPath> paths, CgPath folder) {
        return TreeEditModel.super.canDrop(paths, folder) && mayWrite(folder);
    }

    /** The files among {@code paths}, which an editor area opens where they are dropped. Folders are not opened. */
    @Nullable
    @Override
    public Object transfer(List<CgPath> paths) {
        List<Resource> files = new ArrayList<>();
        for (CgPath path : paths) {
            if (!tree.isDirectory(path)) files.add(Resource.of(path));
        }
        return files.isEmpty() ? null : new DraggedResources(files);
    }

    @Override
    public String nameOf(CgPath path) {
        return path.name();
    }

    @Override
    public String noun() {
        return "file";
    }

    @Override
    public void move(List<CgPath> paths, Target<CgPath> to) {
        transfer(paths, to.parent(), false);
    }

    @Override
    public void copy(List<CgPath> paths, Target<CgPath> to) {
        transfer(paths, to.parent(), true);
    }

    /**
     * Moves or copies into {@code folder}, one batch, each file on its own.
     *
     * <p>A copy never overwrites: a taken name gets VS Code's incremental one, whether it is pasted back
     * where it came from or onto a namesake elsewhere. A move onto a namesake would clobber a file with no
     * undo underneath, so it is refused and named. A move to where it already is does nothing.</p>
     */
    private void transfer(List<CgPath> paths, CgPath folder, boolean copying) {
        List<String> taken = namesIn(folder);
        workbench.workspace().files().batch(copying ? "copy files" : "move files", batch -> {
            for (CgPath source : paths) {
                CgPath into = folder.resolve(source.name());
                if (copying) {
                    if (taken.contains(into.name())) {
                        into = folder.resolve(FileOperations.incrementalName(source.name(), taken));
                    }
                    taken.add(into.name());
                    batch.copy(Resource.of(source), Resource.of(into));
                } else if (into.equals(source)) {
                    continue;
                } else if (taken.contains(into.name())) {
                    Notifications.show(Notification.error("Cannot move " + source.name())
                            .withDetail(folder.name() + " already has a " + into.name()));
                } else {
                    taken.add(into.name());
                    batch.rename(Resource.of(source), Resource.of(into), false);
                }
            }
        });
    }

    /**
     * Deletes, behind {@code explorer.confirmDelete}.
     *
     * <p>A tab on a deleted file closes with it: a save from it would recreate what was just removed.</p>
     *
     * <p><b>Unsaved work is asked about, always</b> -- VS Code's rule ({@code fileActions.ts}), whatever the
     * confirm setting says, because it is the one delete that loses something no trash holds. On yes the
     * edits are reverted first, so the tab closes like any clean one and no backup of them outlives the
     * file. A file deleted from elsewhere is different: its unsaved tab stays, see
     * {@code EditorService.closeDeleted}.</p>
     */
    @Override
    public void delete(List<CgPath> paths) {
        List<Document> unsaved = unsavedUnder(paths);
        Runnable deleteFiles = () -> workbench.workspace().files().batch("delete files", batch -> {
            for (CgPath path : paths) batch.delete(Resource.of(path));
        }).then(result -> {
            List<Resource> failed = new ArrayList<>();
            for (FileOperations.Failure failure : result.failures()) failed.add(failure.resource());
            for (CgPath path : paths) {
                if (!failed.contains(Resource.of(path))) workbench.editors().closeDeleted(Resource.of(path));
            }
        });
        if (!unsaved.isEmpty()) {
            Runnable revertThenDelete = () -> {
                List<CgReply<?>> reverts = new ArrayList<>();
                for (Document document : unsaved) reverts.add(workbench.documents().revert(document));
                // ALWAYS, not then: the author has already agreed to lose these edits, and a revert
                // that fails must not keep the file they asked to delete.
                CgReply.all(reverts).always(deleteFiles);
            };
            asking(paths)
                    .detail(undoable(paths) + "\nYour unsaved changes will be lost.")
                    .delete("Delete", revertThenDelete)
                    .open(tree);
            return;
        }
        if (!Boolean.TRUE.equals(workbench.resolve(WorkbenchSettings.CONFIRM_DELETE))) {
            deleteFiles.run();
            return;
        }
        asking(paths)
                .detail(undoable(paths))
                .delete("Delete", deleteFiles)
                .open(tree);
    }

    /** Open documents with unsaved work at or under {@code paths}. */
    private List<Document> unsavedUnder(List<CgPath> paths) {
        List<Document> unsaved = new ArrayList<>();
        for (Document document : workbench.documents().dirty()) {
            String key = document.resource().toString();
            for (CgPath path : paths) {
                String target = Resource.of(path).toString();
                if (key.equals(target) || key.startsWith(target + "/")) {
                    unsaved.add(document);
                    break;
                }
            }
        }
        return unsaved;
    }

    // For one folder, what goes with it and how much: the files listed under it, which leaves out excluded folders
    private String undoable(List<CgPath> paths) {
        String undo = "You can undo this with " + KeyStroke.parse(UndoCommands.UNDO_CHORD) + ".";
        if (paths.size() != 1 || !tree.isDirectory(paths.get(0))) return undo;
        String under = paths.get(0) + "/";
        int files = 0;
        for (CgPath file : tree.source().knownFiles()) {
            if (file.toString().startsWith(under)) files++;
        }
        String goes = "All files and subdirectories will be deleted.\n";
        return goes + (files == 0 ? undo : files + (files == 1 ? " file" : " files") + " \u00b7 " + undo);
    }

    // One file or folder is asked about with its picture
    private Confirmation asking(List<CgPath> paths) {
        Confirmation asked = new Confirmation(confirmation(paths));
        if (paths.size() == 1) {
            CgPath path = paths.get(0);
            asked.icon(pictureOf(path));
            List<String> where = foldersTo(path);
            if (!where.isEmpty()) asked.location(middleElided(where), String.join("/", where));
        }
        return asked;
    }

    // Each folder from the project's top down to the one {@code path} is in; none for something at the top
    private List<String> foldersTo(CgPath path) {
        List<String> folders = new ArrayList<>();
        if (path.isProjectRoot()) return folders;
        for (CgPath at = path.parent(); !at.isProjectRoot(); at = at.parent()) folders.add(0, at.name());
        return folders;
    }

    // Both ends of a deep path say the most: which module, and what it is in
    private static String middleElided(List<String> folders) {
        int size = folders.size();
        if (size <= 4) return String.join("/", folders);
        return folders.get(0) + "/" + folders.get(1) + "/\u2026/" + folders.get(size - 2) + "/" + folders.get(size - 1);
    }

    // A picture file on this computer is its own thumbnail; anything else wears its icon from the tree
    private UIElement pictureOf(CgPath path) {
        boolean directory = tree.isDirectory(path);
        Path disk = workbench.workspace().diskPath(Resource.of(path));
        if (!directory && disk != null && CgImageTypes.isPicture(path.name())) {
            return new UIImage(disk.toString().replace('\\', '/'));
        }
        SymbolIcon icon = new SymbolIcon();
        if (directory) {
            // As its row in the tree: the name's folder glyph, which a module or source root's class replaces
            FileIconTheme theme = FileIconTheme.getDefault();
            CgUiImage folder = theme.imageFor(path.name(), true, false);
            CgUiImage painted = folder == null ? CgUiImage.NONE : folder;
            icon.showNothing();
            StyleGroup.defaultPipeline(icon.getStyle().getGeneralGroup(), g -> g.overlay(painted));
            icon.swapPrefixedClass(ProjectFileTree.FILETYPE_PREFIX, theme.classFor(path.name(), true));
            icon.swapPrefixedClass(ProjectFileTree.NODEROLE_PREFIX, SymbolIcon.classFor(tree.source().roleOf(path)));
        } else {
            SymbolInfo declared = workbench.workspace().symbolOf(Resource.of(path));
            icon.showFile(path.name(), declared, disk);
            // The system's icons carry their own margin, so the sheet draws them larger
            if (declared == null && SystemIcons.is(FileIconTheme.getDefault().iconFor(path.name(), () -> disk))) {
                icon.addClass("system-icon");
            }
        }
        return icon;
    }

    private String confirmation(List<CgPath> paths) {
        if (paths.size() > 1) return "Delete " + paths.size() + " items?";
        CgPath path = paths.get(0);
        return tree.isDirectory(path) ? "Delete directory \"" + path.name() + "\"?"
                : "Delete " + path.name() + "?";
    }

    @Override
    public void rename(CgPath path, String name) {
        workbench.workspace().files().rename(Resource.of(path), Resource.of(path.parent().resolve(name)), false);
    }

    /** The stem, so the first keystroke does not take the extension with it. */
    @Override
    public int renameSelectionEnd(CgPath path, String name) {
        return name.lastIndexOf('.');
    }

    @Override
    public boolean acceptsName(CgPath path, String name) {
        return ProjectFileTree.isWellFormedName(name);
    }

    @Nullable
    @Override
    public String freeNameFor(CgPath path, String name) {
        return tree.freeNameFor(path, name);
    }

    /** Into a selected folder or beside a selected file — and with nothing selected, the first project. */
    @Nullable
    @Override
    public Target<CgPath> pasteTarget(List<CgPath> selection) {
        if (!selection.isEmpty()) return TreeEditModel.super.pasteTarget(selection);
        List<CgPath> roots = tree.source().roots();
        return roots.isEmpty() ? null : new Target<>(roots.get(0), -1);
    }

    /** Full {@code project:dir/file} paths, one per line, so a paste into a script or a message is useful. */
    @Override
    public String clipboardText(List<CgPath> paths) {
        StringBuilder text = new StringBuilder();
        for (CgPath path : paths) {
            if (text.length() > 0) text.append('\n');
            text.append(path);
        }
        return text.toString();
    }

    @Override
    public void copiedOut(List<CgPath> paths, Consumer<Object> add) {
        ExplorerFiles.export(workbench, tree, paths, add);
    }

    @Override
    public boolean takesForeign() {
        return true;
    }

    @Override
    public boolean canDropForeign(Object payload, CgPath folder) {
        return mayWrite(folder) && (TransferData.find(payload, TransferFiles.class) != null
                || TransferData.find(payload, TransferPicture.class) != null
                || LinkedPicture.is(TransferData.find(payload, String.class)));
    }

    @Override
    public void dropForeign(Object payload, Target<CgPath> into) {
        TransferFiles files = TransferData.find(payload, TransferFiles.class);
        if (files != null) {
            ProjectImport.files(workbench, files.files(), into.parent(), added -> { });
            return;
        }
        TransferPicture picture = TransferData.find(payload, TransferPicture.class);
        if (picture != null) {
            ProjectImport.picture(workbench, picture, into.parent(), path -> { });
            return;
        }
        String link = TransferData.find(payload, String.class);
        if (LinkedPicture.is(link)) download(link, into.parent());
    }

    private void download(String link, CgPath folder) {
        LinkedFiles.fetch(link, files -> ProjectImport.files(workbench, files.files(), folder, added -> { }));
    }

    @Override
    public void pasteForeign(Target<CgPath> into) {
        UiClipboard.process().read(TransferFiles.class).then(files -> {
            if (files != null) {
                ProjectImport.files(workbench, files.files(), into.parent(), added -> { });
                return;
            }
            UiClipboard.process().read(TransferPicture.class).then(picture -> {
                if (picture != null) {
                    ProjectImport.picture(workbench, picture, into.parent(), path -> { });
                    return;
                }
                UiClipboard.process().read(String.class).then(text -> {
                    if (LinkedPicture.is(text)) download(text, into.parent());
                });
            });
        });
    }

    /** Unknown is yes: a stale answer that greys a command is worse than a refusal the server explains. */
    private boolean mayWrite(CgPath path) {
        return workbench.workspace().capabilities().mayWrite(Resource.of(path));
    }

    private List<String> namesIn(CgPath folder) {
        List<String> names = new ArrayList<>();
        for (CgPath child : workbench.projects().children(folder)) names.add(child.name());
        return names;
    }
}
