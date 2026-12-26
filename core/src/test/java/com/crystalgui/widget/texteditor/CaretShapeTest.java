package com.crystalgui.widget.texteditor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;


import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UINode;

/** CSS {@code caret-shape} over the editor's own caret style, and {@code outline-color: auto}. */
public class CaretShapeTest extends UiDocumentTestBase {

    @Test
    public void theSheetPicksTheShape() {
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.styles().addStylesheet(StyleSheet.parse("texteditor { width: 300px; height: 100px; caret-width: 2px; }"
                + " .block { caret-shape: block; } .under { caret-shape: underscore; outline-color: auto; color: #00ff00; }"));
        TextEditor editor = new TextEditor("wolves");
        document.append(editor);
        document.focus().requestFocus(editor);
        for (int i = 0; i < 3; i++) frame();
        assertEquals(TextEditor.CaretStyle.LINE, editor.shownCaretStyle());
        editor.addClass("block");
        for (int i = 0; i < 3; i++) frame();
        assertEquals(TextEditor.CaretStyle.BLOCK, editor.shownCaretStyle());
        assertTrue("a block covers a character", caret(editor).box().width() > 3f);
        editor.removeClass("block");
        editor.addClass("under");
        for (int i = 0; i < 3; i++) frame();
        assertEquals(2f, caret(editor).box().height(), 0.5f);
        assertEquals(0xFF00FF00, editor.computedStyle().argb(StylePropertyRegistry.OUTLINE_COLOR));
    }

    private static UIElement caret(UINode in) {
        if (in instanceof UIElement element && element.hasClass(TextEditor.CARET_CLASS)) return element;
        if (in instanceof UIElement element && element.shadowRoot() != null) {
            UIElement found = caret(element.shadowRoot());
            if (found != null) return found;
        }
        for (UINode child : in.children()) {
            UIElement found = caret(child);
            if (found != null) return found;
        }
        return null;
    }
}
