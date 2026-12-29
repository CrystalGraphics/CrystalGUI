package com.crystalgui.ui.service;

import java.nio.file.Path;
import java.util.List;

/**
 * Files and folders on the clipboard, as Explorer or Finder copies them.
 *
 * <pre>{@code
 * UiClipboard.process().put(TransferData.of(TransferFiles.copied(path)));
 * UiClipboard.process().read(TransferFiles.class).then(files -> { if (files != null) importFiles(files.files()); });
 * }</pre>
 *
 * @param cut the files were cut, and pasting them moves them
 */
public record TransferFiles(List<Path> files, boolean cut) {

    public TransferFiles {
        files = List.copyOf(files);
    }

    public static TransferFiles copied(Path... files) {
        return new TransferFiles(List.of(files), false);
    }
}
