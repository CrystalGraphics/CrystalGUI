package com.crystalgui.widget.text;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.style.property.visual.text.TextTransform;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code text-transform} changes what is drawn and measured, never the string. */
public class TextTransformTest extends UiDocumentTestBase {

    @Test
    public void eachFormKeepsTheLength() {
        assertEquals("FEED THE WOLF-PACK", TextTransform.UPPERCASE.apply("Feed the wolf-pack"));
        assertEquals("feed the wolf-pack", TextTransform.LOWERCASE.apply("FEED the Wolf-Pack"));
        assertEquals("Feed The Wolf-Pack (Now)", TextTransform.CAPITALIZE.apply("feed the wolf-pack (now)"));
        assertEquals(1, TextTransform.UPPERCASE.apply("ß").length());
    }

    @Test
    public void aLabelIsShapedTransformedAndItsStringIsNot() {
        document.styles().addStylesheet(StyleSheet.parse(".row { flex-direction: row; align-items: flex-start; }"
                + " .up { text-transform: uppercase; }"));
        UIElement row = new UIElement().addClass("row");
        UIText text = new UIText("wolves");
        row.append(text);
        document.append(row);
        frame();
        float lower = text.box().width();
        row.addClass("up");
        frame();
        assertTrue("capitals are wider", text.box().width() > lower);
        assertEquals("wolves", text.getText());
        assertEquals("WOLVES", text.displayedText());
        row.removeClass("up");
        frame();
        assertEquals(lower, text.box().width(), 0.5f);
    }
}
