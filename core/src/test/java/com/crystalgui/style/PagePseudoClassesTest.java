package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code :first}, {@code :left} and {@code :right} are {@code @page}'s: they read, and match nothing. */
public class PagePseudoClassesTest extends UiDocumentTestBase {

    @Test
    public void thePagePseudoClassesReadAndMatchNothing() {
        document.styles().addStylesheet(StyleSheet.parse(":first, :left, :right { opacity: 0.5; } .a { opacity: 0.25; }"));
        UIElement a = new UIElement().addClass("a");
        document.append(a);
        frame();
        assertEquals("the rule after them still applies", 0.25f, a.computedStyle().get(com.crystalgui.style.property.StylePropertyRegistry.OPACITY), 0f);
        assertEquals(PseudoClasses.FIRST, PseudoClasses.lookup("first"));
    }
}
