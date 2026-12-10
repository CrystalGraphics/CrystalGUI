package com.crystalgui.widget.control;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;

/** A text field's glyphs follow {@code font-weight} and {@code text-align}, and a click lands on what is drawn. */
public class TextFieldStyleTest extends UiDocumentTestBase {

    private TextField field(String css) {
        document.removeAll();
        document.styles().addStylesheet(StyleSheet.parse("." + "f" + css.hashCode() + " { width: 300px; " + css + " }"));
        TextField field = new TextField();
        field.addClass("f" + css.hashCode());
        field.setText("Wolves howl");
        document.append(field);
        frame();
        return field;
    }

    @Test
    public void boldTextIsWider() {
        float normal = field("font-weight: 400;").caretX(11);
        assertTrue(field("font-weight: 900;").caretX(11) > normal);
    }

    @Test
    public void aRightAlignedFieldPutsItsTextAtItsEnd() {
        TextField field = field("text-align: right;");
        assertEquals("a click at the left edge is before the text", 0, field.indexAt(8f));
        float end = field.box().border().left + field.box().padding().left + field.box().contentBoxWidth();
        assertEquals("a click just inside the right edge is after the last letter", 11, field.indexAt(end - 0.5f));
        assertEquals("and one letter in is before it", 10, field.indexAt(end - (field.caretX(11) - field.caretX(10)) + 0.5f));
        assertTrue("the middle is still before the text", field.indexAt(100f) == 0);
    }
}
