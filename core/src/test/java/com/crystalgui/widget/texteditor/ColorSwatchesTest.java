package com.crystalgui.widget.texteditor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.crystalgraphics.platform.input.CgKeyCodes;

import com.crystalgui.text.syntax.SyntaxToken;
import com.crystalgui.text.syntax.SyntaxTokenizer;
import com.crystalgui.ui.dom.UIElement;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.Test;

/** A square before each colour in the text, which the text makes room for and nothing else notices. */
public class ColorSwatchesTest extends EditorTestBase {

    private static final String CSS = "a { color: #ff0000; top: 0; }\nb { background: rgb(0 128 0), gold; }\nplain";

    /** What a grammar would say of it. */
    private static final SyntaxTokenizer COLORS = (document, from, to) -> {
        List<SyntaxToken> tokens = new ArrayList<>();
        Matcher found = Pattern.compile("(#[0-9a-f]+)|(rgb)|(gold|plain)").matcher(document.toString());
        while (found.find()) {
            tokens.add(new SyntaxToken(found.start(), found.end(),
                    found.group(1) != null ? "value.color" : found.group(2) != null ? "value.function" : "value"));
        }
        return tokens;
    };

    private List<UIElement> shown() {
        List<UIElement> shown = new ArrayList<>();
        for (UIElement each : allWithClass(TextEditor.COLOR_SWATCH_CLASS)) if (each.isDisplayed()) shown.add(each);
        return shown;
    }

    private void show(String text) {
        build(text);
        editor.setTokenizer(COLORS);
        showEditor();
    }

    @Test
    public void eachColorHasItsSquareInItsRoom() {
        show(CSS);
        List<UIElement> squares = shown();
        assertEquals(3, squares.size());
        assertEquals(0xFFFF0000, squares.get(0).getStyle().getGeneralGroup().backgroundColor());
        assertEquals(0xFF008000, squares.get(1).getStyle().getGeneralGroup().backgroundColor());
        assertEquals(0xFFFFD700, squares.get(2).getStyle().getGeneralGroup().backgroundColor());

        int hash = CSS.indexOf('#');
        assertEquals("a { color:   #ff0000; top: 0; }", renderedLines().get(0));
        float left = squares.get(0).box().x(), right = left + squares.get(0).box().width();
        assertTrue(left + " after the space", left >= editor.codeLeftPad() + editor.widthOf(0, hash - 1));
        assertTrue(right + " before the #", right <= editor.codeLeftPad() + editor.widthOf(0, hash));
    }

    /** The room isn't in the document: every place in it is just before the colour. */
    @Test
    public void aPressOnASquareLandsBeforeItsColor() {
        show(CSS);
        int hash = CSS.indexOf('#');
        float right = editor.textOriginX() + editor.widthOf(0, hash);
        for (float back = 1f; back < editor.roomBefore(0, hash) - 1f; back += 2f) {
            assertEquals(hash, editor.offsetAtLocal(right - back, editor.lineHeight() / 2f));
        }
        assertEquals(CSS, editor.getText());
    }

    /** It stays, and follows the colour, while the grammar has yet to read what is being typed. */
    @Test
    public void typingAColorKeepsItsSquare() {
        show("a { color: #ff0; }");
        editor.setCaret("a { color: #ff0".length());
        type("000");
        editor.updateWindow();
        assertEquals("a { color:   #ff0000; }", renderedLines().get(0));
        assertEquals(1, shown().size());
        assertEquals(0xFFFF0000, shown().get(0).getStyle().getGeneralGroup().backgroundColor());

        editor.setCaret(0);
        type("xx");
        editor.updateWindow();
        assertEquals("xxa { color:   #ff0000; }", renderedLines().get(0));
    }

    @Test
    public void aLineAddedAboveMovesTheSquaresDown() {
        show(CSS);
        editor.setCaret(0);
        key(CgKeyCodes.KEY_RETURN);
        editor.updateWindow();
        assertEquals("a { color:   #ff0000; top: 0; }", renderedLines().get(1));
        assertEquals("plain", renderedLines().get(3));
    }
}
