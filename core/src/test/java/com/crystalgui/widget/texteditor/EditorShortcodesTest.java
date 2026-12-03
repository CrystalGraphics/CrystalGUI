package com.crystalgui.widget.texteditor;

import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgui.text.Rope;
import com.crystalgui.text.syntax.Language;
import com.crystalgui.text.syntax.SyntaxToken;
import com.crystalgui.text.syntax.SyntaxTokenizer;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

/** Discord's emoji shortcodes in the editor: anywhere in plain text, and only inside comments in a code language. */
public class EditorShortcodesTest extends EditorTestBase {

    private static final String SOB = new String(new int[] {0x1F62D}, 0, 1);

    /** Stands in for a grammar: {@code //} to the end of its line is a comment, everything else is code. */
    private static final class LineComments implements SyntaxTokenizer {
        @Override
        public List<SyntaxToken> tokenize(Rope document, int from, int to) {
            String text = document.toString();
            List<SyntaxToken> tokens = new ArrayList<>();
            for (int at = text.indexOf("//"); at >= 0; at = text.indexOf("//", at + 2)) {
                int end = text.indexOf('\n', at);
                tokens.add(new SyntaxToken(at, end < 0 ? text.length() : end, "comment"));
                if (end < 0) break;
                at = end - 1;
            }
            return tokens;
        }
    }

    private void endOfText() {
        editor.setCaret(editor.buffer().length());
    }

    @Test
    public void plainTextTakesAWholeShortcode() {
        build("");
        showEditor();
        type("so sad :sob:");
        assertEquals("so sad " + SOB, editor.buffer().document().toString());
        assertEquals("the caret after the emoji", editor.buffer().length(), editor.getCaret());
    }

    @Test
    public void tabTakesTheFirstMatchFromTheList() {
        build("");
        showEditor();
        type(":pregnant_m");
        key(CgKeyCodes.KEY_TAB);
        assertEquals(new String(new int[] {0x1FAC3}, 0, 1), editor.buffer().document().toString());
    }

    @Test
    public void codeTakesShortcodesOnlyInsideComments() {
        build("int a = 1;\n");
        editor.setLanguage(Language.JAVA);
        editor.setTokenizer(new LineComments());
        showEditor();
        endOfText();
        type(":sob:");
        assertEquals("code keeps its colons", "int a = 1;\n:sob:", editor.buffer().document().toString());

        type(" // nice :sob:");
        assertEquals("a comment takes the emoji", "int a = 1;\n:sob: // nice " + SOB, editor.buffer().document().toString());
    }

    @Test
    public void modEOpensThePickerAndEscapeOrAPressClosesIt() {
        com.crystalgui.widget.composite.emoji.EmojiCommands.register();
        build("hello ");
        showEditor();
        editor.setCaret(editor.buffer().length());
        settle();
        key(CgKeyCodes.KEY_E, com.crystalgraphics.platform.input.CgModifiers.CTRL);
        assertTrue("Mod+E opened it", editor.emojiPicker().isOpen());
        type("sob");
        assertEquals("the search took the typing, not the editor", "hello ", editor.buffer().document().toString());
        key(CgKeyCodes.KEY_ESCAPE);
        assertFalse("Escape closed it, search typed or not", editor.emojiPicker().isOpen());

        key(CgKeyCodes.KEY_E, com.crystalgraphics.platform.input.CgModifiers.CTRL);
        assertTrue(editor.emojiPicker().isOpen());
        pressAt(Math.round(editor.box().worldX() + 20), Math.round(editor.box().worldY() + 5));
        assertFalse("a press back in the editor closed it", editor.emojiPicker().isOpen());
    }

    @Test
    public void codeOffersThePickerOnlyInsideComments() {
        build("int a = 1; // x");
        editor.setLanguage(Language.JAVA);
        editor.setTokenizer(new LineComments());
        showEditor();
        editor.setCaret(3);
        assertNull("in code", editor.getData(com.crystalgui.ui.data.UiDataKeys.EMOJI_PICKER));
        editor.setCaret(editor.buffer().length());
        assertNotNull("in a comment", editor.getData(com.crystalgui.ui.data.UiDataKeys.EMOJI_PICKER));
    }

    @Test
    public void shortcodesCanBeTurnedOff() {
        build("");
        editor.setEmojiShortcodes(false);
        showEditor();
        type(":sob:");
        assertEquals(":sob:", editor.buffer().document().toString());
    }
}
