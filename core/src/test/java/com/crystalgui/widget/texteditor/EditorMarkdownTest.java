package com.crystalgui.widget.texteditor;

import static org.junit.Assert.assertEquals;

import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgModifiers;
import com.crystalgui.markdown.syntax.MarkdownTokenizer;
import com.crystalgui.text.syntax.Language;
import org.junit.Test;

/** Markdown's own answers to the editor's keys, and that they are no other language's. */
public class EditorMarkdownTest extends EditorTestBase {

    private void markdown(String text) {
        build(text);
        editor.setLanguage(Language.MARKDOWN);
        editor.setTokenizer(new MarkdownTokenizer(null));
        editor.setCaret(text.length());
        settle();
    }

    private void holds(String text) {
        assertEquals(text, editor.buffer().document().toString());
    }

    @Test
    public void aListIsTypedWithEnterTabAndBackspace() {
        markdown("1. a");
        key(CgKeyCodes.KEY_RETURN);
        type("b");
        key(CgKeyCodes.KEY_TAB);
        holds("1. a\n   1. b");
        key(CgKeyCodes.KEY_RETURN);
        key(CgKeyCodes.KEY_RETURN);
        holds("1. a\n   1. b\n2. ");
        key(CgKeyCodes.KEY_BACK);
        holds("1. a\n   1. b\n");
    }

    @Test
    public void ctrlBIsBoldAndComesOffAgain() {
        markdown("a word");
        key(CgKeyCodes.KEY_B, CgModifiers.CTRL);
        holds("a **word**");
        key(CgKeyCodes.KEY_B, CgModifiers.CTRL);
        holds("a word");
    }

    @Test
    public void aFenceIsThreeTicks() {
        markdown("");
        type("```");
        holds("```");
        type("java");
        key(CgKeyCodes.KEY_RETURN);
        holds("```java\n");
    }

    @Test
    public void noOtherLanguageHasThem() {
        build("- a");
        editor.setCaret(3);
        settle();
        key(CgKeyCodes.KEY_RETURN);
        holds("- a\n");
        key(CgKeyCodes.KEY_B, CgModifiers.CTRL);
        holds("- a\n");
    }
}
