package com.crystalgui.widget.texteditor;

import com.crystalgui.core.signal.Connection;
import com.crystalgui.ui.service.TransferProvider;
import com.crystalgui.ui.service.UiClipboard;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.overlay.Menu;
import com.crystalgui.widget.overlay.Popover;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The ways of pasting into an editor, as VS Code's: the best one at once with a button beside it for the others, plain,
 * or chosen first. The ways themselves are the {@link TransferProvider}s offered on the {@code PasteEvent}; one offered
 * only for a picture's address is listed, and the address is what is pasted until it is chosen.
 */
final class EditorPaste {

    private static final String PLAIN = "Paste as plain text";

    private final TextEditor editor;
    private final List<Connection> watching = new ArrayList<>(3);
    @Nullable
    private Popover button;
    @Nullable
    private Menu menu;

    EditorPaste(TextEditor editor) {
        this.editor = editor;
    }

    /** Pastes the best way there is, {@code own} where nothing offers one. */
    void paste(Consumer<String> own) {
        dismiss();
        UiClipboard.process().offers(editor, (ways, chosen) -> {
            if (ways.isEmpty() && chosen.isEmpty()) {
                UiClipboard.process().pasteText(own);
                return;
            }
            List<TransferProvider<?>> others = new ArrayList<>(chosen);
            if (!ways.isEmpty()) {
                others.addAll(0, ways.subList(1, ways.size()));
                others.add(plain(own));
            }
            editor.buffer().history().breakMergeRun();
            // A conversion or a file copy lands later: the button waits for the text it writes
            watching.add(editor.buffer().onChanged.connect(change -> {
                stopWatching();
                editor.document().scheduler().after(editor, 0, () -> offer(others));
            }));
            if (ways.isEmpty()) UiClipboard.process().pasteText(own);
            else UiClipboard.process().take(ways.get(0));
        });
    }

    void pastePlain(Consumer<String> own) {
        dismiss();
        UiClipboard.process().pasteText(own);
    }

    /** Opens the ways there are to paste, at the caret. */
    void pasteAs(Consumer<String> own) {
        dismiss();
        UiClipboard.process().offers(editor, (ways, chosen) -> {
            List<TransferProvider<?>> choices = new ArrayList<>(ways);
            choices.addAll(chosen);
            choices.add(plain(own));
            float[] at = editor.anchorInWindow(editor.getCaret());
            if (at == null || editor.document() == null) return;
            open(choices, at[0], at[1] + at[2], false);
        });
    }

    private TransferProvider<String> plain(Consumer<String> own) {
        return TransferProvider.of(String.class, PLAIN, own);
    }

    private void offer(List<TransferProvider<?>> others) {
        float[] at = editor.anchorInWindow(editor.getCaret());
        if (at == null || editor.document() == null) return;
        Button paste = new Button("Paste options");
        Popover popover = new Popover();
        popover.addClass("editor-paste-options");
        popover.setMode(Popover.Mode.MANUAL);
        popover.restoresFocus(false);
        popover.append(paste);
        Popover.hostFor(editor.document(), editor).append(popover);
        popover.showAt(at[0], at[1] + at[2], null);
        button = popover;
        paste.onPressed.connect(() -> {
            float[] now = editor.anchorInWindow(editor.getCaret());
            if (now == null) return;
            dismiss();
            open(others, now[0], now[1] + now[2], true);
        });
        // Gone once the text or the caret is no longer the paste's
        int version = editor.buffer().version(), caret = editor.getCaret();
        Runnable stale = () -> {
            if (editor.buffer().version() != version || editor.getCaret() != caret) dismiss();
        };
        watching.add(editor.onSelectionChanged.connect(stale::run));
        watching.add(editor.buffer().onChanged.connect(change -> dismiss()));
        watching.add(editor.onWindowChanged.connect(this::dismiss));
    }

    /** @param replaces whether a choice takes the place of the paste just made */
    private void open(List<TransferProvider<?>> choices, float x, float y, boolean replaces) {
        Menu opened = new Menu();
        for (TransferProvider<?> choice : choices) {
            opened.addItem(choice.label()).onPressed.connect(() -> {
                if (editor.isReadOnly()) return;
                if (replaces) editor.buffer().history().undo();
                else editor.buffer().history().breakMergeRun();
                UiClipboard.process().take(choice);
            });
        }
        Popover.hostFor(editor.document(), editor).append(opened);
        opened.showAt(x, y, null);
        menu = opened;
    }

    void dismiss() {
        stopWatching();
        if (button != null) {
            button.hide();
            button.removeSelf();
            button = null;
        }
        if (menu != null) {
            menu.removeSelf();
            menu = null;
        }
    }

    private void stopWatching() {
        for (Connection each : watching) each.disconnect();
        watching.clear();
    }
}
