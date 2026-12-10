package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.border.BorderRadiusProperties;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code em} in corner radii and outline widths follows the element's font size. */
public class EmLengthTest extends UiDocumentTestBase {

    @Test
    public void radiiAndOutlinesTakeEm() {
        document.styles().addStylesheet(StyleSheet.parse(".card { font-size: 10px; border-radius: 1em;"
                + " outline: 0.2em solid red; outline-offset: 0.5em; } .card.big { font-size: 30px; }"));
        UIElement card = new UIElement().addClass("card");
        document.append(card);
        frame();
        check(card, 10f);
        card.addClass("big");
        frame();
        check(card, 30f);
    }

    private static void check(UIElement card, float font) {
        ComputedStyle style = card.computedStyle();
        assertEquals(font, style.get(BorderRadiusProperties.TOP_LEFT_X).value, 0.01f);
        assertEquals(font * 0.2f, style.get(StylePropertyRegistry.OUTLINE_WIDTH).value, 0.01f);
        assertEquals(font * 0.5f, style.get(StylePropertyRegistry.OUTLINE_OFFSET_TOP).value, 0.01f);
    }
}
