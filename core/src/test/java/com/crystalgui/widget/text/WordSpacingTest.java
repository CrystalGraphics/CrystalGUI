package com.crystalgui.widget.text;

import static org.junit.Assert.assertEquals;

import java.lang.reflect.Method;

import org.junit.Test;

import com.crystalgraphics.api.text.CgShapedParagraph;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;

/** {@code word-spacing} widens each space and no other character. */
public class WordSpacingTest extends UiDocumentTestBase {

    @Test
    public void eachSpaceTakesItOnce() {
        document.styles().addStylesheet(StyleSheet.parse("text { font-size: 20px; }"
                + " .wide { word-spacing: 12px; }"));
        // A non-ASCII letter first, so the byte offsets and the characters differ
        UIText text = new UIText("é wolves at the lake");
        document.append(text);
        frame();
        float usual = inked(text);
        text.addClass("wide");
        frame();
        assertEquals(usual + 4 * 12f, inked(text), 1.01f);
        text.removeClass("wide");
        frame();
        assertEquals(usual, inked(text), 0.5f);
    }

    /** The laid-out text's own width: its box fills the document. */
    private static float inked(UIText text) {
        try {
            Method shaped = UIText.class.getDeclaredMethod("ensureShaped");
            shaped.setAccessible(true);
            return ((CgShapedParagraph) shaped.invoke(text)).layout(0f, 0f).totalWidth();
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }
}
