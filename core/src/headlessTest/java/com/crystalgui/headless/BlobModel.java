package com.crystalgui.headless;

import com.crystalgui.core.signal.Signal;
import com.crystalgui.core.undo.UndoStack;
import com.crystalgui.document.DocumentModel;

/** A document that isn't text, so it isn't edited together: a change on disk under unsaved work conflicts. */
final class BlobModel implements DocumentModel {

    private byte[] bytes;
    private int version;
    private final Signal.Action onChanged = new Signal.Action();
    private final UndoStack history = new UndoStack();

    BlobModel(byte[] bytes) {
        this.bytes = bytes;
    }

    void edit(byte[] next) {
        bytes = next;
        version++;
        onChanged.emit();
    }

    @Override
    public byte[] encode() {
        return bytes;
    }

    @Override
    public void adopt(byte[] next) {
        edit(next);
    }

    @Override
    public int version() {
        return version;
    }

    @Override
    public UndoStack history() {
        return history;
    }

    @Override
    public Signal.Action onChanged() {
        return onChanged;
    }
}
