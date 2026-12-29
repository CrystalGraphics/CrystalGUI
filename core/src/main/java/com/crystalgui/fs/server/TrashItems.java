package com.crystalgui.fs.server;

import com.crystalgui.fs.CgFileError;
import com.crystalgui.fs.CgFileSystemException;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.provider.CgFileSystem;

import java.util.ArrayList;
import java.util.List;

/** What both trashes do with the workspace's files: copy a deleted tree out, and write it back. */
final class TrashItems {

    /** One captured file: its path relative to what was deleted, {@code ""} for a deleted file itself. */
    record Item(String relativePath, byte[] content) {
    }

    private TrashItems() {
    }

    static List<Item> capture(CgFileSystem files, CgPath path) {
        List<Item> items = new ArrayList<>();
        captureInto(files, path, path, items);
        return items;
    }

    private static void captureInto(CgFileSystem files, CgPath root, CgPath at, List<Item> out) {
        if (files.stat(at).isDirectory()) {
            files.list(at).forEach(child -> captureInto(files, root, at.resolve(child.name()), out));
            return;
        }
        String relative = at.equals(root) ? "" : at.path().substring(root.path().length() + 1);
        out.add(new Item(relative, files.read(at)));
    }

    /** Refuses when something has taken the name: restoring over it would be a second deletion. */
    static void restore(CgFileSystem files, CgPath original, boolean directory, List<Item> items) {
        if (files.exists(original)) {
            throw new CgFileSystemException(CgFileError.FILE_EXISTS, "something is already at " + original);
        }
        for (Item item : items) {
            CgPath target = item.relativePath().isEmpty() ? original : original.resolve(item.relativePath());
            makeFolders(files, target.parent());
            files.write(target, item.content(), true, false);
        }
        // An empty folder captures no items
        if (directory) makeFolders(files, original);
    }

    private static void makeFolders(CgFileSystem files, CgPath folder) {
        if (folder == null || folder.isProjectRoot() || files.exists(folder)) return;
        makeFolders(files, folder.parent());
        files.mkdir(folder);
    }
}
