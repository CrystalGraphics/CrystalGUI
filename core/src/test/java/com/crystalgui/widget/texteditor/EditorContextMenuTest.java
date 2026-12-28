package com.crystalgui.widget.texteditor;

import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.core.command.CommandContext;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.command.MenuEntry;
import com.crystalgui.core.command.MenuId;
import com.crystalgui.core.command.MenuSection;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.input.keymap.Keymap;
import com.crystalgui.widget.overlay.Menu;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** An editor's right-click menu lists what applies to where it was opened, and opens about the text under the pointer. */
public class EditorContextMenuTest extends EditorTestBase {

    private List<String> rows() {
        List<String> rows = new ArrayList<>();
        for (MenuSection section : Commands.process().sections(MenuId.EDITOR_CONTEXT, CommandContext.of(editor))) {
            for (MenuEntry entry : section.entries()) {
                rows.add(entry instanceof MenuEntry.Item item ? item.command().getLabel() : ((MenuEntry.Submenu) entry).title());
            }
        }
        return rows;
    }

    private void rightPress(int offset) {
        float[] at = editor.anchorInWindow(offset);
        float scale = document.styles().layoutZoom();
        int x = Math.round((at[0] + 1f) * scale), y = Math.round((at[1] + at[2] / 2f) * scale);
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(x, y, 0, 0, -1, false, 0f, 0L));
        document.frame(0.016f, 600, 400);
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(x, y, 0, 0, CgMouseCodes.RIGHT_BUTTON, true, 0f, 1L));
        document.frame(0.016f, 600, 400);
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(x, y, 0, 0, CgMouseCodes.RIGHT_BUTTON, false, 0f, 2L));
        document.frame(0.016f, 600, 400);
    }

    @Test
    public void cutAndCopyAreOnlyThereWithASelection() {
        build("one two" + NL + "three");
        assertFalse(rows().contains("Cut"));
        assertFalse(rows().contains("Copy"));
        assertTrue(rows().contains("Paste"));
        editor.setSelection(0, 3);
        assertEquals(List.of("Cut", "Copy", "Paste"), rows().stream().filter(List.of("Cut", "Copy", "Paste")::contains).toList());
        editor.setReadOnly(true);
        assertFalse("nothing to cut from", rows().contains("Cut"));
        assertTrue(rows().contains("Copy"));
        assertFalse(rows().contains("Paste"));
    }

    @Test
    public void rowsOfOtherLanguagesAndOfFilesAreLeftOut() {
        build("plain");
        assertFalse("Markdown's", lists("Format"));
        assertTrue("no file, no path to copy", Commands.process().sections(MenuId.EDITOR_COPY_SPECIAL, CommandContext.of(editor)).isEmpty());
        assertTrue(Commands.process().sections(MenuId.EDITOR_OPEN_IN, CommandContext.of(editor)).isEmpty());
        assertFalse("no engine, no declarations", rows().contains("Show Context Actions"));
    }

    /** Whether the menu, which drops a submenu with nothing in it, has a row called {@code title}. */
    private boolean lists(String title) {
        rightPress(1);
        return menu().getItems().stream().anyMatch(item -> title.equals(item.getText()));
    }

    private Menu menu() {
        for (UIElement at : document.querySelectorAll("menu")) {
            if (at instanceof Menu menu && menu.isOpen()) return menu;
        }
        return null;
    }

    @Test
    public void aRowNeverShowsAKeyThatDoesSomethingElseHere() {
        build("plain");
        assertEquals("Ctrl+B", String.valueOf(Keymap.acceleratorFor(editor, EditorCommands.GO_TO_DEFINITION)));
        editor.keymap().bind("Mod+B", EditorCommands.PREFIX + "selectLine");
        assertNull(Keymap.acceleratorFor(editor, EditorCommands.GO_TO_DEFINITION));
    }

    @Test
    public void aRightPressMovesTheCaretUnlessItLandsOnTheSelection() {
        build("one two" + NL + "three");
        rightPress(5);
        assertNotNull(menu());
        assertEquals(5, editor.getCaret());
        assertFalse(editor.hasSelection());

        editor.setSelection(0, 6);
        rightPress(2);
        assertEquals("kept, for the menu to copy", "one tw", editor.getSelectedText());
        menu().hide();
        rightPress(10);
        assertFalse("off it, it goes", editor.hasSelection());
        assertEquals(10, editor.getCaret());
    }
}
