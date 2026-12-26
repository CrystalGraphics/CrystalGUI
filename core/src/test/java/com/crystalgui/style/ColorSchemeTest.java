package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code color-scheme} chooses {@code light-dark()}'s side for an element and what is inside it. */
public class ColorSchemeTest extends UiDocumentTestBase {

    private static int color(UIElement element) {
        return element.computedStyle().get(StylePropertyRegistry.COLOR);
    }

    @Test
    public void theElementAndItsContentsTakeTheSide() {
        document.styles().addStylesheet(StyleSheet.parse(".light { color-scheme: light; } .dark { color-scheme: dark; }"
                + " .back { color-scheme: light dark; } .say { color: light-dark(red, blue); }"));
        UIElement light = new UIElement().addClass("light");
        UIElement inside = new UIElement().addClass("say");
        UIElement dark = new UIElement().addClass("dark").addClass("say");
        UIElement back = new UIElement().addClass("back").addClass("say");
        UIElement plain = new UIElement().addClass("say");
        light.append(inside);
        light.append(dark);
        light.append(back);
        document.append(light);
        document.append(plain);
        frame();
        frame();
        assertEquals(0xFFFF0000, color(inside));
        assertEquals(0xFF0000FF, color(dark));
        assertEquals(color(plain), color(back));
    }
}
