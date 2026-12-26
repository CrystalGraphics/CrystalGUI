package com.crystalgui.ui.box;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code content-visibility: hidden}: the contents of an element are not laid out, painted or hit. */
public class ContentVisibilityTest extends UiDocumentTestBase {

    @Test
    public void hiddenContentsHaveNoBoxAndComeBack() {
        document.styles().addStylesheet(StyleSheet.parse(
                ".card { width: 100px; } .kid { width: 40px; height: 40px; } .skip { content-visibility: hidden; }"));
        UIElement card = new UIElement().addClass("card");
        UIElement kid = new UIElement().addClass("kid");
        card.append(kid);
        document.append(card);
        document.update(400, 300);
        assertNotNull(kid.box());
        assertEquals(40f, card.box().height(), 0.01f);
        card.addClass("skip");
        document.update(400, 300);
        assertNotNull("the element itself still has its box", card.box());
        assertNull("what is inside has none", kid.box());
        assertEquals("and gives the card no height", 0f, card.box().height(), 0.01f);
        card.removeClass("skip");
        document.update(400, 300);
        assertNotNull(kid.box());
        assertEquals(40f, card.box().height(), 0.01f);
    }
}
