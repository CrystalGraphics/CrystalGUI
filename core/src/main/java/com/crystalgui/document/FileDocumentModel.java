package com.crystalgui.document;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * A file on this computer that its viewer reads for itself, such as a film a player streams: nothing is held, so its
 * size does not matter.
 *
 * <pre>{@code
 * if (document.model() instanceof FileDocumentModel streamed) player = CgMedia.open(streamed.file().toString());
 * }</pre>
 *
 * <p>{@link #encode} reads the whole file, for a caller that saves a copy of it.</p>
 */
public final class FileDocumentModel extends AbstractDocumentModel {

    private final Path file;

    public FileDocumentModel(Path file) {
        this.file = file;
    }

    public Path file() {
        return file;
    }

    @Override
    public byte[] encode() {
        try {
            return Files.readAllBytes(file);
        } catch (IOException unreadable) {
            throw new UncheckedIOException(unreadable);
        }
    }

    /** The file changed: what is on disk is what this holds. */
    @Override
    public void adopt(byte[] ignored) {
        adopted();
    }
}
