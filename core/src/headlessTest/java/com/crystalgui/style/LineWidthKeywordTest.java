package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** {@code thin}, {@code medium} and {@code thick} everywhere a line's width is written. */
public class LineWidthKeywordTest {

    @Test
    public void theLonghandsAndShorthandsTakeThem() {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(".a { align-self: flex-start; width: 40px; height: 40px;"
                + " border-style: solid; border-top-width: thick; border-left-width: thin; border-right-width: medium; outline-width: thick; }"
                + " .b { align-self: flex-start; width: 40px; height: 40px; border-style: solid; border-width: thick; }"));
        UIElement a = new UIElement().addClass("a"), b = new UIElement().addClass("b");
        document.append(a);
        document.append(b);
        document.update(200f, 200f);
        assertEquals(5f, a.box().border().top, 0.01f);
        assertEquals(1f, a.box().border().left, 0.01f);
        assertEquals(3f, a.box().border().right, 0.01f);
        assertEquals(5f, a.computedStyle().get(StylePropertyRegistry.OUTLINE_WIDTH).resolve(40f), 0.01f);
        assertEquals(5f, b.box().border().bottom, 0.01f);
    }
}
