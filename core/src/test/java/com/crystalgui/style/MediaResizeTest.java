package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.ShadowRoot;
import com.crystalgui.ui.dom.UIElement;

/** A resize across an {@code @media} breakpoint, which re-matches only what the rules under it can choose. */
public class MediaResizeTest extends UiDocumentTestBase {

    private static final int RED = 0xFFFF0000, LIME = 0xFF00FF00;

    private static int colour(UIElement element) {
        return element.computedStyle().get(StylePropertyRegistry.COLOR);
    }

    @Test
    public void aBreakpointReachesClassesWhatInheritsAndShadowParts() {
        UIElement card = new UIElement().addClass("card");
        UIElement child = new UIElement();
        card.append(child);
        UIElement host = new UIElement().addClass("host");
        ShadowRoot shadow = host.attachShadow();
        UIElement part = new UIElement();
        part.set(Attribute.PART, "mark");
        shadow.append(part);
        document.append(card);
        document.append(host);
        document.styles().addStylesheet(StyleSheet.parse(".card, .host::part(mark) { color: red; }"
                + " @media (min-width: 500px) { .card, .host::part(mark) { color: lime; } }"));

        document.update(400, 300);
        assertEquals(RED, colour(card));
        assertEquals(RED, colour(part));

        document.update(600, 300);
        assertEquals(LIME, colour(card));
        assertEquals(LIME, colour(child));
        assertEquals(LIME, colour(part));

        document.update(400, 300);
        assertEquals(RED, colour(card));
        assertEquals(RED, colour(child));
        assertEquals(RED, colour(part));
    }
}
