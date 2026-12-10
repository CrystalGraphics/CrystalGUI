package com.crystalgui.widget.text;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;

/** {@code line-height} sets each line box, and {@code text-align} places each line of a wrapped paragraph. */
public class TextLinesTest extends UiDocumentTestBase {

    private UIText text(String content, String css) {
        document.styles().addStylesheet(StyleSheet.parse("#t { font-size: 20px; " + css + " }"));
        UIText text = new UIText(content);
        text.setId("t");
        document.append(text);
        frame();
        return text;
    }

    @Test
    public void lineHeightIsTimesTheFontSize() {
        assertEquals(80f, text("first\nsecond", "line-height: 2;").box().height(), 0.5f);
    }

    @Test
    public void eachWrappedLineIsAlignedOnItsOwn() {
        UIText text = text("wwwwwwwwwwwwwwww\ni", "text-align: right; line-height: 2; width: 300px;");
        assertEquals("nothing at the left of the short line", -1, text.offsetAt(5f, 60f));
        assertNotEquals("its character is at the right", -1, text.offsetAt(298f, 60f));
    }
}
